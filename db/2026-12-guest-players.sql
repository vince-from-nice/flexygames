-- Guest players: a friend brought to a session by a player, without an account.
-- The site has 10 shared guest accounts, "Invité 1" to "Invité 10" (usernames guest-01 to guest-10): a player picks
-- one that is not yet in the session, and may type the friend's first name. The application creates the 10 accounts
-- itself at its first start (BootStrap).
-- Three new nullable columns:
--   uzer.guest: true for the 10 guest accounts;
--   participation.invited_by_id: the player who brought the guest to that session;
--   participation.guest_name: the friend's first name typed by that player ("Romain"), shown instead of "Invité 3".
--
-- Production runs with dbCreate: update, so Hibernate adds these columns itself at the first start of the new version.
-- This script does the same by hand, for a database updated before the deploy or managed without dbCreate: update.
-- It can run more than once. Nothing to migrate: NULL in guest reads as a registered player.

ALTER TABLE uzer ADD COLUMN IF NOT EXISTS guest boolean;
ALTER TABLE participation ADD COLUMN IF NOT EXISTS invited_by_id bigint;
ALTER TABLE participation ADD COLUMN IF NOT EXISTS guest_name varchar(30);

DO $$
BEGIN
	IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_participation_invited_by') THEN
		ALTER TABLE participation ADD CONSTRAINT fk_participation_invited_by FOREIGN KEY (invited_by_id) REFERENCES uzer (id);
	END IF;
END $$;

-- Rollback (after deploying the previous version; drops the guests' participations and the 10 guest accounts first):
-- DELETE FROM participation WHERE player_id IN (SELECT id FROM uzer WHERE guest = true);
-- (also delete their rows from the join table between uzer and role: \dt *role* in psql shows its name)
-- DELETE FROM uzer WHERE guest = true;
-- ALTER TABLE participation DROP CONSTRAINT IF EXISTS fk_participation_invited_by;
-- ALTER TABLE participation DROP COLUMN IF EXISTS guest_name;
-- ALTER TABLE participation DROP COLUMN IF EXISTS invited_by_id;
-- ALTER TABLE uzer DROP COLUMN IF EXISTS guest;
