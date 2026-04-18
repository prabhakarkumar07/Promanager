-- =========================================
-- V1__initial_schema.sql
-- Full schema for multi-tenant issue tracker
-- =========================================

-- Extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";     -- Full-text search via trigrams
CREATE EXTENSION IF NOT EXISTS "btree_gin";   -- GIN index support

-- =========================================
-- TENANTS
-- =========================================
CREATE TABLE tenants (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug        VARCHAR(63) NOT NULL UNIQUE,
    name        VARCHAR(255) NOT NULL,
    plan        VARCHAR(50) NOT NULL DEFAULT 'FREE',  -- FREE, PRO, ENTERPRISE
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    settings    JSONB,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =========================================
-- USERS
-- =========================================
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    email           VARCHAR(320) NOT NULL,
    username        VARCHAR(50) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255),
    avatar_url      VARCHAR(512),
    timezone        VARCHAR(50) DEFAULT 'UTC',
    locale          VARCHAR(10) DEFAULT 'en',
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, email),
    UNIQUE (tenant_id, username)
);

-- =========================================
-- ROLES & PERMISSIONS
-- =========================================
CREATE TABLE roles (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id   UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    system_role BOOLEAN NOT NULL DEFAULT FALSE,  -- Built-in roles
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, name)
);

CREATE TABLE permissions (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name        VARCHAR(100) NOT NULL UNIQUE,  -- e.g. issue:create, project:admin
    description TEXT
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE user_roles (
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id     UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    scope_type  VARCHAR(20) DEFAULT 'GLOBAL',
    scope_id    UUID,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    assigned_by UUID REFERENCES users(id),

    PRIMARY KEY (user_id, role_id, scope_type, scope_id)
);

-- =========================================
-- REFRESH TOKENS
-- =========================================
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    tenant_id   UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked     BOOLEAN NOT NULL DEFAULT FALSE,
    user_agent  VARCHAR(512),
    ip_address  INET,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =========================================
-- PROJECTS
-- =========================================
CREATE TABLE projects (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    key             VARCHAR(10) NOT NULL,           -- e.g. PROJ, BUG
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    avatar_url      VARCHAR(512),
    visibility      VARCHAR(20) NOT NULL DEFAULT 'PRIVATE',  -- PRIVATE, INTERNAL, PUBLIC
    owner_id        UUID NOT NULL REFERENCES users(id),
    default_assignee_id UUID REFERENCES users(id),
    archived        BOOLEAN NOT NULL DEFAULT FALSE,
    settings        JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, key)
);

CREATE TABLE project_members (
    project_id  UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role        VARCHAR(20) NOT NULL DEFAULT 'MEMBER',  -- OWNER, ADMIN, MEMBER, VIEWER
    added_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    added_by    UUID REFERENCES users(id),
    PRIMARY KEY (project_id, user_id)
);

-- =========================================
-- WORKFLOW
-- =========================================
CREATE TABLE workflows (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id   UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    project_id  UUID REFERENCES projects(id) ON DELETE CASCADE,  -- NULL = global
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE workflow_statuses (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    workflow_id     UUID NOT NULL REFERENCES workflows(id) ON DELETE CASCADE,
    name            VARCHAR(100) NOT NULL,
    color           VARCHAR(7),          -- HEX
    category        VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',  -- TODO, IN_PROGRESS, DONE
    position        INT NOT NULL DEFAULT 0,
    is_initial      BOOLEAN NOT NULL DEFAULT FALSE,
    is_final        BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE workflow_transitions (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    workflow_id     UUID NOT NULL REFERENCES workflows(id) ON DELETE CASCADE,
    from_status_id  UUID REFERENCES workflow_statuses(id) ON DELETE CASCADE,  -- NULL = any
    to_status_id    UUID NOT NULL REFERENCES workflow_statuses(id) ON DELETE CASCADE,
    name            VARCHAR(100),
    required_role   VARCHAR(50)
);

-- =========================================
-- ISSUES
-- =========================================
CREATE TABLE issues (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    project_id      UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    issue_number    BIGINT NOT NULL,            -- Project-scoped sequential number
    key             VARCHAR(20) NOT NULL,       -- e.g. PROJ-42
    title           VARCHAR(500) NOT NULL,
    description     TEXT,
    type            VARCHAR(20) NOT NULL DEFAULT 'TASK',  -- EPIC, STORY, TASK, BUG, SUB_TASK
    status_id       UUID REFERENCES workflow_statuses(id),
    priority        VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',  -- CRITICAL, HIGH, MEDIUM, LOW, NONE
    reporter_id     UUID NOT NULL REFERENCES users(id),
    assignee_id     UUID REFERENCES users(id),
    parent_id       UUID REFERENCES issues(id) ON DELETE SET NULL,  -- Epic/Story hierarchy
    epic_id         UUID REFERENCES issues(id) ON DELETE SET NULL,
    story_points    DECIMAL(5,1),
    due_date        DATE,
    start_date      DATE,
    environment     VARCHAR(255),
    resolution      VARCHAR(50),               -- FIXED, WONT_FIX, DUPLICATE, etc.
    resolved_at     TIMESTAMPTZ,
    archived        BOOLEAN NOT NULL DEFAULT FALSE,
    search_vector   TSVECTOR,                  -- Full-text search
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, project_id, issue_number),
    UNIQUE (tenant_id, key)
);

-- Auto-increment issue_number per project
CREATE SEQUENCE IF NOT EXISTS issue_number_seq START 1;

CREATE TABLE issue_labels (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id   UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    project_id  UUID REFERENCES projects(id) ON DELETE CASCADE,
    name        VARCHAR(100) NOT NULL,
    color       VARCHAR(7),
    UNIQUE (tenant_id, project_id, name)
);

CREATE TABLE issue_label_assignments (
    issue_id    UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    label_id    UUID NOT NULL REFERENCES issue_labels(id) ON DELETE CASCADE,
    PRIMARY KEY (issue_id, label_id)
);

CREATE TABLE issue_watchers (
    issue_id    UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (issue_id, user_id)
);

CREATE TABLE issue_links (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    source_issue_id UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    target_issue_id UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    link_type       VARCHAR(50) NOT NULL,  -- BLOCKS, DUPLICATES, RELATES_TO, CLONES
    created_by      UUID REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =========================================
-- COMMENTS
-- =========================================
CREATE TABLE comments (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id   UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    issue_id    UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    author_id   UUID NOT NULL REFERENCES users(id),
    parent_id   UUID REFERENCES comments(id) ON DELETE CASCADE,  -- Threaded comments
    body        TEXT NOT NULL,
    body_format VARCHAR(20) DEFAULT 'MARKDOWN',
    edited      BOOLEAN NOT NULL DEFAULT FALSE,
    edited_at   TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =========================================
-- ATTACHMENTS
-- =========================================
CREATE TABLE attachments (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    issue_id        UUID REFERENCES issues(id) ON DELETE CASCADE,
    comment_id      UUID REFERENCES comments(id) ON DELETE CASCADE,
    uploader_id     UUID NOT NULL REFERENCES users(id),
    filename        VARCHAR(255) NOT NULL,
    original_name   VARCHAR(255) NOT NULL,
    content_type    VARCHAR(100),
    file_size       BIGINT,
    storage_key     VARCHAR(512) NOT NULL,  -- MinIO object key
    thumbnail_key   VARCHAR(512),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (issue_id IS NOT NULL OR comment_id IS NOT NULL)
);

-- =========================================
-- ACTIVITY / AUDIT LOG
-- =========================================
CREATE TABLE activity_log (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    entity_type     VARCHAR(50) NOT NULL,   -- ISSUE, PROJECT, USER, etc.
    entity_id       UUID NOT NULL,
    actor_id        UUID REFERENCES users(id),
    action          VARCHAR(100) NOT NULL,  -- CREATED, UPDATED, STATUS_CHANGED, etc.
    field_name      VARCHAR(100),
    old_value       TEXT,
    new_value       TEXT,
    metadata        JSONB,
    ip_address      INET,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =========================================
-- NOTIFICATIONS
-- =========================================
CREATE TABLE notifications (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    recipient_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    actor_id        UUID REFERENCES users(id),
    type            VARCHAR(100) NOT NULL,   -- ISSUE_ASSIGNED, COMMENT_ADDED, etc.
    entity_type     VARCHAR(50),
    entity_id       UUID,
    title           VARCHAR(500),
    body            TEXT,
    read            BOOLEAN NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =========================================
-- SPRINTS
-- =========================================
CREATE TABLE sprints (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    project_id      UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    goal            TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'PLANNED',  -- PLANNED, ACTIVE, COMPLETED
    start_date      DATE,
    end_date        DATE,
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE sprint_issues (
    sprint_id   UUID NOT NULL REFERENCES sprints(id) ON DELETE CASCADE,
    issue_id    UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    added_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (sprint_id, issue_id)
);

-- =========================================
-- INDEXES
-- =========================================
CREATE INDEX idx_users_tenant ON users(tenant_id);
CREATE INDEX idx_users_email ON users(tenant_id, email);
CREATE INDEX idx_projects_tenant ON projects(tenant_id);
CREATE INDEX idx_issues_tenant ON issues(tenant_id);
CREATE INDEX idx_issues_project ON issues(project_id);
CREATE INDEX idx_issues_assignee ON issues(assignee_id);
CREATE INDEX idx_issues_reporter ON issues(reporter_id);
CREATE INDEX idx_issues_status ON issues(status_id);
CREATE INDEX idx_issues_type ON issues(type);
CREATE INDEX idx_issues_priority ON issues(priority);
CREATE INDEX idx_issues_parent ON issues(parent_id);
CREATE INDEX idx_issues_epic ON issues(epic_id);
CREATE INDEX idx_issues_created ON issues(created_at DESC);
CREATE INDEX idx_issues_search ON issues USING GIN(search_vector);
CREATE INDEX idx_issues_title_trgm ON issues USING GIN(title gin_trgm_ops);
CREATE INDEX idx_comments_issue ON comments(issue_id);
CREATE INDEX idx_activity_entity ON activity_log(entity_type, entity_id);
CREATE INDEX idx_activity_tenant ON activity_log(tenant_id, created_at DESC);
CREATE INDEX idx_notifications_recipient ON notifications(recipient_id, read, created_at DESC);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id, revoked);
CREATE INDEX idx_attachments_issue ON attachments(issue_id);

-- =========================================
-- TRIGGERS - Auto update search_vector
-- =========================================
CREATE OR REPLACE FUNCTION update_issue_search_vector()
RETURNS TRIGGER AS $$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('english', COALESCE(NEW.key, '')), 'A') ||
        setweight(to_tsvector('english', COALESCE(NEW.title, '')), 'B') ||
        setweight(to_tsvector('english', COALESCE(NEW.description, '')), 'C');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_issue_search_vector
    BEFORE INSERT OR UPDATE OF title, description ON issues
    FOR EACH ROW EXECUTE FUNCTION update_issue_search_vector();

-- Auto-update updated_at
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON users FOR EACH ROW EXECUTE FUNCTION update_updated_at();
CREATE TRIGGER trg_projects_updated_at BEFORE UPDATE ON projects FOR EACH ROW EXECUTE FUNCTION update_updated_at();
CREATE TRIGGER trg_issues_updated_at BEFORE UPDATE ON issues FOR EACH ROW EXECUTE FUNCTION update_updated_at();
CREATE TRIGGER trg_comments_updated_at BEFORE UPDATE ON comments FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- =========================================
-- SEED: Default permissions
-- =========================================
INSERT INTO permissions(name, description) VALUES
  ('user:read',          'View user profiles'),
  ('user:manage',        'Create/update/deactivate users'),
  ('project:read',       'View projects'),
  ('project:create',     'Create projects'),
  ('project:manage',     'Update/archive projects'),
  ('project:admin',      'Full project administration'),
  ('issue:read',         'View issues'),
  ('issue:create',       'Create issues'),
  ('issue:update',       'Update issues'),
  ('issue:delete',       'Delete issues'),
  ('issue:assign',       'Assign issues'),
  ('issue:transition',   'Transition issue status'),
  ('comment:create',     'Create comments'),
  ('comment:update_own', 'Update own comments'),
  ('comment:delete_own', 'Delete own comments'),
  ('comment:moderate',   'Moderate all comments'),
  ('attachment:upload',  'Upload attachments'),
  ('attachment:delete',  'Delete attachments'),
  ('sprint:manage',      'Manage sprints'),
  ('workflow:manage',    'Manage workflows'),
  ('admin:tenant',       'Tenant-level administration'),
  ('admin:global',       'Global system administration');
