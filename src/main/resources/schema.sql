CREATE TABLE IF NOT EXISTS sprints (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    project_id      UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    goal            TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    start_date      DATE,
    end_date        DATE,
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS sprint_issues (
    sprint_id   UUID NOT NULL REFERENCES sprints(id) ON DELETE CASCADE,
    issue_id    UUID NOT NULL REFERENCES issues(id) ON DELETE CASCADE,
    added_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (sprint_id, issue_id)
);

CREATE INDEX IF NOT EXISTS idx_sprint_issues_lookup
    ON sprint_issues(sprint_id, issue_id);
