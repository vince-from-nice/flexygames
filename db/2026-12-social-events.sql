-- Social event session groups: dedicated groups for social outings (drinks, dinners, team events),
-- alongside training and competition groups.
-- Three schema changes:
--   session_group.social: true for a social event group (NULL reads as false).
--   session.custom_location: optional free-text location (bar, restaurant, address or URL) for social sessions.
--   session.playground_id: becomes nullable so social sessions do not require a registered Playground.
--
-- IMPORTANT: Production runs with dbCreate: update, which adds the two new columns automatically at startup,
-- but Hibernate does NOT drop an existing NOT NULL constraint on session.playground_id.
-- You MUST run this script on production (especially the DROP NOT NULL statement) before creating social sessions
-- without a playground. It is idempotent and safe to run more than once.

ALTER TABLE session_group ADD COLUMN IF NOT EXISTS social boolean;
ALTER TABLE session ADD COLUMN IF NOT EXISTS custom_location varchar(200);
ALTER TABLE session ALTER COLUMN playground_id DROP NOT NULL;

-- Rollback (after deploying the previous version and assigning a playground to / deleting any social sessions):
-- ALTER TABLE session ALTER COLUMN playground_id SET NOT NULL;
-- ALTER TABLE session DROP COLUMN IF EXISTS custom_location;
-- ALTER TABLE session_group DROP COLUMN IF EXISTS social;
