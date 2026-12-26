CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY,
    actor_id VARCHAR(120) NOT NULL,
    actor_username VARCHAR(120),
    action VARCHAR(100) NOT NULL,
    target_type VARCHAR(80) NOT NULL,
    target_id VARCHAR(160),
    target_name VARCHAR(255),
    outcome VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    ip_address VARCHAR(64),
    user_agent VARCHAR(500),
    metadata TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_audit_logs_outcome CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED'))
);

CREATE INDEX IF NOT EXISTS ix_audit_logs_occurred_at ON audit_logs(occurred_at DESC);
CREATE INDEX IF NOT EXISTS ix_audit_logs_action ON audit_logs(action);
CREATE INDEX IF NOT EXISTS ix_audit_logs_target ON audit_logs(target_type, target_id);
CREATE INDEX IF NOT EXISTS ix_audit_logs_actor ON audit_logs(actor_id);

CREATE TABLE IF NOT EXISTS system_settings (
    setting_key VARCHAR(100) PRIMARY KEY,
    category VARCHAR(50) NOT NULL,
    label VARCHAR(120) NOT NULL,
    description VARCHAR(500) NOT NULL,
    value_type VARCHAR(20) NOT NULL,
    setting_value VARCHAR(500) NOT NULL,
    default_value VARCHAR(500) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(120) NOT NULL DEFAULT 'system',
    CONSTRAINT ck_system_settings_type CHECK (value_type IN ('STRING', 'INTEGER', 'BOOLEAN', 'EMAIL', 'LOCALE'))
);

INSERT INTO system_settings (setting_key, category, label, description, value_type, setting_value, default_value, updated_by)
VALUES
    ('app.organization_name', 'general', 'Organization name', 'Display name for the IAM portal and administrative notices.', 'STRING', 'ISTAD IAM', 'ISTAD IAM', 'system'),
    ('app.support_email', 'general', 'Support email', 'Administrative contact address shown to users for account help.', 'EMAIL', 'support@iam.istad.co', 'support@iam.istad.co', 'system'),
    ('auth.registration_enabled', 'authentication', 'Self-service registration', 'Allow new users to register accounts through the public registration endpoint.', 'BOOLEAN', 'true', 'true', 'system'),
    ('auth.default_locale', 'authentication', 'Default locale', 'Default language code used when a new user does not choose a locale (en or km).', 'LOCALE', 'en', 'en', 'system'),
    ('security.max_failed_login_attempts', 'security', 'Max failed login attempts', 'Configured failed sign-in threshold before administrative lockout guidance applies (3-20).', 'INTEGER', '5', '5', 'system'),
    ('security.password_min_length', 'security', 'Minimum password length', 'Minimum password length policy setting for newly created or reset passwords (12-64).', 'INTEGER', '12', '12', 'system'),
    ('session.idle_timeout_minutes', 'sessions', 'Session idle timeout (minutes)', 'Advisory idle session duration policy in minutes (5-1440).', 'INTEGER', '30', '30', 'system')
ON CONFLICT (setting_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS iam_oauth2_client_metadata (
    client_id VARCHAR(100) PRIMARY KEY,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    description VARCHAR(500),
    is_protected BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(120) NOT NULL DEFAULT 'system',
    CONSTRAINT fk_iam_oauth2_client_metadata_client
        FOREIGN KEY (client_id) REFERENCES oauth2_registered_client(client_id) ON DELETE CASCADE
);

INSERT INTO iam_oauth2_client_metadata (client_id, enabled, description, is_protected, updated_by)
SELECT client_id, TRUE,
       CASE
           WHEN client_id = 'iam-react' THEN 'Primary React SPA using OAuth2 Authorization Code + PKCE'
           WHEN client_id = 'iam-web' THEN 'Confidential server-rendered web application client'
           WHEN client_id = 'iam-dcr-bootstrap' THEN 'Bootstrap client for RFC 7591 dynamic client registration'
           ELSE 'Registered OAuth2/OIDC client'
       END,
       client_id IN ('iam-react', 'iam-dcr-bootstrap'),
       'system'
FROM oauth2_registered_client
ON CONFLICT (client_id) DO NOTHING;
