CREATE UNIQUE INDEX IF NOT EXISTS uq_xp_activities_user_type_source
    ON app.xp_activities(user_id, type, source_entity_type, source_entity_id)
    WHERE source_entity_id IS NOT NULL;
