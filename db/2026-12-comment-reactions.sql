-- Emoji reactions of the players to the session comments: one row per comment, player and emoji.
--
-- Production runs with dbCreate: update, so Hibernate creates this table itself at the first start of the new version.
-- This script does the same by hand, for a database updated before the deploy or managed without dbCreate: update.
-- It can run more than once. Nothing to migrate.

CREATE TABLE IF NOT EXISTS session_comment_reaction (
	id bigint NOT NULL PRIMARY KEY,
	version bigint NOT NULL,
	comment_id bigint NOT NULL REFERENCES session_comment (id),
	user_id bigint NOT NULL REFERENCES uzer (id),
	emoji varchar(40) NOT NULL,
	CONSTRAINT uk_session_comment_reaction UNIQUE (user_id, comment_id, emoji)
);

CREATE INDEX IF NOT EXISTS idx_session_comment_reaction_comment ON session_comment_reaction (comment_id);

-- Rollback (after deploying the previous version):
-- DROP TABLE IF EXISTS session_comment_reaction;
