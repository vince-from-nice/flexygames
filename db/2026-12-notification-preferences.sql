-- Notification preferences on the player account.
-- Null used to mean "no choice yet". The application treats that as both channels on, which is how
-- alerts were sent before this column existed. The default keeps new rows on the same behaviour.
--
-- Production runs with dbCreate: update, so Hibernate adds these columns itself at the first start.
-- This script does the same by hand, for a database updated before the deploy or managed without dbCreate: update.
-- It can run more than once.

ALTER TABLE uzer ADD COLUMN IF NOT EXISTS notify_by_email boolean DEFAULT true;
ALTER TABLE uzer ADD COLUMN IF NOT EXISTS notify_by_push boolean DEFAULT true;

UPDATE uzer SET notify_by_email = true WHERE notify_by_email IS NULL;
UPDATE uzer SET notify_by_push = true WHERE notify_by_push IS NULL;

-- Rollback:
-- ALTER TABLE uzer DROP COLUMN IF EXISTS notify_by_push;
-- ALTER TABLE uzer DROP COLUMN IF EXISTS notify_by_email;
