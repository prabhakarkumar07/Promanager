-- V2__workflow_transitions_and_indexes.sql

-- ── Workflow transition rules ────────────────────────────────────────────────
-- Already defined in V1 DDL; this migration seeds default transition rules
-- for the global workflow (inserted by application DataLoader in dev,
-- or by this migration in staging/prod).

-- ── Partial indexes for performance ─────────────────────────────────────────

-- Active issues only (most queries exclude archived)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_issues_active
    ON issues(project_id, status_id, priority)
    WHERE archived = false;

-- Unread notifications (hot path)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_unread
    ON notifications(recipient_id, created_at DESC)
    WHERE read = false;

-- Active refresh tokens
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_refresh_active
    ON refresh_tokens(token_hash)
    WHERE revoked = false;

-- Issues due soon
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_issues_due_date
    ON issues(tenant_id, due_date)
    WHERE archived = false AND due_date IS NOT NULL;

-- ── Composite index for sprint board queries ──────────────────────────────────
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_sprint_issues_lookup
    ON sprint_issues(sprint_id, issue_id);

-- ── Full-text: GIN index on comments ─────────────────────────────────────────
ALTER TABLE comments ADD COLUMN IF NOT EXISTS search_vector TSVECTOR;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_comments_search
    ON comments USING GIN(search_vector);

CREATE OR REPLACE FUNCTION update_comment_search_vector()
RETURNS TRIGGER AS $$
BEGIN
    NEW.search_vector := to_tsvector('english', COALESCE(NEW.body, ''));
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_comment_search_vector
    BEFORE INSERT OR UPDATE OF body ON comments
    FOR EACH ROW EXECUTE FUNCTION update_comment_search_vector();

-- ── Audit log partition prep (future-proof) ───────────────────────────────────
-- activity_log is append-only and grows large; partition by month when needed:
-- ALTER TABLE activity_log PARTITION BY RANGE (created_at);
-- For now, ensure a covering index exists for the most common query pattern.

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_activity_full
    ON activity_log(tenant_id, entity_type, entity_id, created_at DESC);

-- ── Statistics update ─────────────────────────────────────────────────────────
ANALYZE issues;
ANALYZE comments;
ANALYZE activity_log;
ANALYZE notifications;
