ALTER TABLE app.event_notification_subscriptions
    ADD COLUMN IF NOT EXISTS subscribed BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_event_notification_active_event_changes
    ON app.event_notification_subscriptions(event_id, event_changes)
    WHERE subscribed = TRUE;

CREATE INDEX IF NOT EXISTS idx_event_notification_active_slot_available
    ON app.event_notification_subscriptions(event_id, slot_available)
    WHERE subscribed = TRUE;
