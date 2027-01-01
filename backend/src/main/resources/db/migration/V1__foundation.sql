CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE organization (
    id uuid PRIMARY KEY,
    name varchar(160) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE app_user (
    id uuid PRIMARY KEY,
    email varchar(320) NOT NULL UNIQUE,
    password_hash varchar(255) NOT NULL,
    display_name varchar(160) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE organization_member (
    organization_id uuid NOT NULL REFERENCES organization(id),
    user_id uuid NOT NULL REFERENCES app_user(id),
    role varchar(32) NOT NULL CHECK (role IN ('ADMIN','MEMBER')),
    joined_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (organization_id, user_id)
);
CREATE INDEX organization_member_user_idx ON organization_member (user_id);
CREATE TABLE resource (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    name varchar(160) NOT NULL,
    category varchar(80) NOT NULL,
    capacity integer NOT NULL CHECK (capacity > 0),
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (organization_id, name)
);
CREATE TABLE reservation (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    resource_id uuid NOT NULL REFERENCES resource(id),
    user_id uuid NOT NULL REFERENCES app_user(id),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    status varchar(24) NOT NULL CHECK (status IN ('CONFIRMED','CANCELLED','EXPIRED')),
    idempotency_key varchar(128),
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (starts_at < ends_at)
);
CREATE INDEX reservation_org_resource_time_idx ON reservation (organization_id, resource_id, starts_at, ends_at) WHERE status = 'CONFIRMED';
CREATE UNIQUE INDEX reservation_idempotency_idx ON reservation (organization_id, user_id, idempotency_key) WHERE idempotency_key IS NOT NULL;
ALTER TABLE reservation ADD CONSTRAINT reservation_no_overlapping_active
    EXCLUDE USING gist (resource_id WITH =, tstzrange(starts_at, ends_at, '[)') WITH &&)
    WHERE (status = 'CONFIRMED');
CREATE TABLE reservation_request (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    resource_id uuid NOT NULL REFERENCES resource(id),
    user_id uuid NOT NULL REFERENCES app_user(id),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    priority integer NOT NULL DEFAULT 0,
    status varchar(24) NOT NULL CHECK (status IN ('PENDING','WAITLISTED','OFFERED','ALLOCATED','DECLINED','EXPIRED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (starts_at < ends_at)
);
CREATE INDEX request_queue_idx ON reservation_request (organization_id, resource_id, status, priority DESC, created_at);
CREATE TABLE audit_log (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    actor_user_id uuid REFERENCES app_user(id),
    action varchar(80) NOT NULL,
    target_type varchar(80) NOT NULL,
    target_id uuid,
    details jsonb NOT NULL DEFAULT '{}',
    created_at timestamptz NOT NULL DEFAULT now()
);
