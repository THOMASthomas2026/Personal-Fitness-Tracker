ALTER TABLE fitness_account
    ADD COLUMN role VARCHAR(16) NOT NULL DEFAULT 'USER',
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN last_login_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX fitness_account_role_status_idx
    ON fitness_account (role, status);
CREATE INDEX fitness_account_created_at_idx
    ON fitness_account (created_at);

CREATE TABLE admin_audit (
    id BIGSERIAL PRIMARY KEY,
    actor_account_id BIGINT,
    actor_email VARCHAR(254) NOT NULL,
    target_account_id BIGINT,
    target_email VARCHAR(254) NOT NULL,
    action VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX admin_audit_created_at_idx
    ON admin_audit (created_at DESC);
