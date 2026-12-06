-- Guest players: a friend brought to a session by a player, without an account.
-- Two new nullable columns on the users table (uzer).
--
-- Production runs with dbCreate: update, so Hibernate adds these columns itself at the first start of the new version.
-- This script does the same by hand, for a database updated before the deploy or managed without dbCreate: update.
-- It can run more than once. Nothing to migrate: NULL in guest reads as a registered player.

ALTER TABLE uzer ADD COLUMN IF NOT EXISTS guest boolean;
ALTER TABLE uzer ADD COLUMN IF NOT EXISTS invited_by_id bigint;

DO $$
BEGIN
	IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_uzer_invited_by') THEN
		ALTER TABLE uzer ADD CONSTRAINT fk_uzer_invited_by FOREIGN KEY (invited_by_id) REFERENCES uzer (id);
	END IF;
END $$;

-- Rollback (after deploying the previous version; drops the guests' accounts and participations first):
-- DELETE FROM participation WHERE player_id IN (SELECT id FROM uzer WHERE guest = true);
-- (also delete their rows from the join table between uzer and role: \dt *role* in psql shows its name)
-- DELETE FROM uzer WHERE guest = true;
-- ALTER TABLE uzer DROP CONSTRAINT IF EXISTS fk_uzer_invited_by;
-- ALTER TABLE uzer DROP COLUMN IF EXISTS invited_by_id;
-- ALTER TABLE uzer DROP COLUMN IF EXISTS guest;
