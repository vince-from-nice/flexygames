-- Preferred language on the player account: fr or en.
-- Null means the player has not chosen yet. The site then follows the session, then the browser.
-- Mails and push messages fall back to French until a language is stored.
--
-- Production runs with dbCreate: update, so Hibernate adds this column itself at the first start.
-- This script does the same by hand, for a database updated before the deploy or managed without dbCreate: update.
-- It can run more than once.

ALTER TABLE uzer ADD COLUMN IF NOT EXISTS language varchar(255);

-- Rollback:
-- ALTER TABLE uzer DROP COLUMN IF EXISTS language;
