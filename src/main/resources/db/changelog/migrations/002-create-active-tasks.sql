-- liquibase formatted sql
-- changeset naryndrive:002-create-active-tasks

CREATE TABLE active_tasks (
    task_id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    device_id           UUID NOT NULL,
    task_type           VARCHAR(10)  NOT NULL CHECK (task_type IN ('RIDE','DELIVERY')),
    status              VARCHAR(15)  NOT NULL DEFAULT 'PENDING'
                            CHECK (status IN ('PENDING','ACCEPTED','COMPLETED','EXPIRED','CANCELLED')),

    -- PostGIS geography columns (SRID 4326 = WGS84)
    pickup_point        GEOGRAPHY(POINT, 4326) NOT NULL,
    dest_point          GEOGRAPHY(POINT, 4326) NOT NULL,

    -- Masked phone: full number stored, only shared after accept
    phone_number        VARCHAR(20) NOT NULL,

    -- Requester metadata
    requester_lang      VARCHAR(5)  NOT NULL DEFAULT 'ru',

    -- Driver fields (null until accepted)
    driver_device_id    UUID,
    driver_point        GEOGRAPHY(POINT, 4326),
    last_driver_update  TIMESTAMP,

    -- Lifecycle
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    assigned_at         TIMESTAMP,
    completed_at        TIMESTAMP,
    expires_at          TIMESTAMP NOT NULL DEFAULT (NOW() + INTERVAL '2 hours'),

    -- Optimistic locking
    version             BIGINT NOT NULL DEFAULT 0
);

-- Index for proximity queries
CREATE INDEX idx_active_tasks_pickup_gist
    ON active_tasks USING GIST (pickup_point);

-- Index for status filtering
CREATE INDEX idx_active_tasks_status
    ON active_tasks (status);

-- Index for device lookups
CREATE INDEX idx_active_tasks_device_id
    ON active_tasks (device_id);

-- Index for expiry cleanup
CREATE INDEX idx_active_tasks_expires_at
    ON active_tasks (expires_at)
    WHERE status = 'PENDING';
