ALTER TABLE reservation DROP CONSTRAINT IF EXISTS reservation_status_check;
ALTER TABLE reservation ADD CONSTRAINT reservation_status_check
    CHECK (status IN ('CONFIRMED','OFFERED','CANCELLED','EXPIRED'));
ALTER TABLE reservation DROP CONSTRAINT IF EXISTS reservation_no_overlapping_active;
ALTER TABLE reservation ADD CONSTRAINT reservation_no_overlapping_active
    EXCLUDE USING gist (resource_id WITH =, tstzrange(starts_at, ends_at, '[)') WITH &&)
    WHERE (status IN ('CONFIRMED','OFFERED'));

ALTER TABLE reservation_request DROP CONSTRAINT IF EXISTS reservation_request_status_check;
ALTER TABLE reservation_request ADD CONSTRAINT reservation_request_status_check
    CHECK (status IN ('PENDING','WAITLISTED','OFFERED','ALLOCATED','DECLINED','EXPIRED'));
ALTER TABLE reservation_request ADD COLUMN offered_at timestamptz;
ALTER TABLE reservation_request ADD COLUMN offer_expires_at timestamptz;
ALTER TABLE reservation_request ADD COLUMN offered_reservation_id uuid REFERENCES reservation(id);
ALTER TABLE reservation_request ADD CONSTRAINT reservation_request_offer_fields_check CHECK (
    (status = 'OFFERED' AND offered_at IS NOT NULL AND offer_expires_at IS NOT NULL AND offered_reservation_id IS NOT NULL)
    OR status <> 'OFFERED'
);
CREATE UNIQUE INDEX reservation_request_offer_reservation_idx
    ON reservation_request (offered_reservation_id) WHERE offered_reservation_id IS NOT NULL;
CREATE INDEX reservation_request_offer_expiration_idx
    ON reservation_request (offer_expires_at) WHERE status = 'OFFERED';

CREATE TABLE notification (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    user_id uuid NOT NULL REFERENCES app_user(id),
    type varchar(48) NOT NULL,
    title varchar(160) NOT NULL,
    message varchar(1000) NOT NULL,
    related_id uuid,
    created_at timestamptz NOT NULL DEFAULT now(),
    read_at timestamptz
);
CREATE INDEX notification_inbox_idx ON notification (organization_id, user_id, created_at DESC);

CREATE TABLE fairness_score (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    reservation_request_id uuid NOT NULL REFERENCES reservation_request(id),
    score double precision NOT NULL,
    priority_component double precision NOT NULL,
    waiting_component double precision NOT NULL,
    history_penalty double precision NOT NULL,
    eligibility_reason varchar(160) NOT NULL,
    calculated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX fairness_score_request_idx ON fairness_score (reservation_request_id, calculated_at DESC);
