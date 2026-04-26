UPDATE app.club_members cm
SET role = 'ADMIN'::app.club_member_role,
    updated_at = now()
FROM app.clubs c
WHERE c.id = cm.club_id
  AND c.leader_user_id = cm.user_id
  AND cm.role = 'LEADER'::app.club_member_role;