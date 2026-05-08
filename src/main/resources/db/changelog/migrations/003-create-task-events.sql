-- liquibase formatted sql
-- changeset naryndrive:003-create-task-events

CREATE TABLE task_events (
    event_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id         UUID NOT NULL REFERENCES active_tasks(task_id) ON DELETE CASCADE,
    event_type      VARCHAR(30) NOT NULL,
    actor_device_id UUID,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    payload         JSONB
);

CREATE INDEX idx_task_events_task_id ON task_events (task_id);
