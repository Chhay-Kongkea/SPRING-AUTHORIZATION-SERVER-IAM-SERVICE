CREATE TABLE account_activity (
    id UUID PRIMARY KEY,
    user_uuid UUID NOT NULL REFERENCES users(uuid),
    event_type VARCHAR(80) NOT NULL,
    description VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_account_activity_user_time ON account_activity(user_uuid, occurred_at DESC);

CREATE TABLE account_deactivation_requests (
    id UUID PRIMARY KEY,
    user_uuid UUID NOT NULL REFERENCES users(uuid),
    status VARCHAR(30) NOT NULL,
    reason VARCHAR(500),
    requested_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_deactivation_user_time ON account_deactivation_requests(user_uuid, requested_at DESC);
