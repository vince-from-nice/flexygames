-- Guest players: a friend brought to a session by a player, without an account.
-- The site has 5 shared guest accounts (usernames Guest01 to Guest05): a player types the
-- friend's first name, and the friend gets one of the accounts not yet in the session (never shown). So a session
-- takes 5 guests at most.
-- Production already has Guest01 and Guest02: this script marks them as guest accounts (at the end). The application
-- creates the missing ones, Guest03 to Guest05, itself at its first start (BootStrap), so this script can run before
-- or after that start.
-- Three new nullable columns:
--   uzer.guest: true for the 5 guest accounts;
--   participation.invited_by_id: the player who brought the guest to that session;
--   participation.guest_name: the friend's first name typed by that player ("Romain"), shown instead of the guest account.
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

-- The two guest accounts production already has join the pool. Their first_name is cleared (unused, as each
-- participation carries the invited friend's first name). A guest account's email must be a placeholder under
-- guest.invalid (never mailed), or the application refuses to save it.
UPDATE uzer SET guest = true, first_name = NULL, email = 'guest01@guest.invalid' WHERE username = 'Guest01';
UPDATE uzer SET guest = true, first_name = NULL, email = 'guest02@guest.invalid' WHERE username = 'Guest02';

-- Rollback (after deploying the previous version; drops the guests' participations and the guest accounts first):
-- DELETE FROM participation WHERE player_id IN (SELECT id FROM uzer WHERE guest = true);
-- (also delete their rows from the join table between uzer and role: \dt *role* in psql shows its name)
-- DELETE FROM uzer WHERE guest = true;
-- ALTER TABLE participation DROP CONSTRAINT IF EXISTS fk_participation_invited_by;
-- ALTER TABLE participation DROP COLUMN IF EXISTS guest_name;
-- ALTER TABLE participation DROP COLUMN IF EXISTS invited_by_id;
-- ALTER TABLE uzer DROP COLUMN IF EXISTS guest;
