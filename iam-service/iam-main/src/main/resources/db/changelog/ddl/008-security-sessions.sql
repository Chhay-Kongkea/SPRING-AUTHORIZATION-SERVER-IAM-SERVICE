create table if not exists iam_security_session (
    id uuid primary key,
    user_uuid uuid not null,
    authorization_id varchar(255) not null unique,
    created_at timestamptz not null default current_timestamp,
    last_activity_at timestamptz not null default current_timestamp,
    expires_at timestamptz not null,
    ip_address varchar(255),
    user_agent varchar(1000),
    revoked_at timestamptz,
    constraint fk_iam_security_session_user
        foreign key (user_uuid) references users(uuid)
);

create index if not exists ix_iam_security_session_user_active
    on iam_security_session(user_uuid, revoked_at, expires_at);

create index if not exists ix_iam_security_session_authorization
    on iam_security_session(authorization_id);
