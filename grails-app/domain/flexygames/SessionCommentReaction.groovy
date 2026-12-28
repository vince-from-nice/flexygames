package flexygames

/** One emoji put by a player on a session comment. */
class SessionCommentReaction {

    String emoji

    static belongsTo = [comment: SessionComment, user: User]

    static constraints = {
        emoji(blank: false, maxSize: 40, matches: EMOJI, unique: ['comment', 'user'])
    }

    static mapping = {
        user fetch: 'join'
    }

    private static final String EMOJI_PART = '[\\x{A9}\\x{AE}\\x{203C}\\x{2049}\\x{2122}\\x{2139}\\x{2190}-\\x{2BFF}\\x{3030}\\x{303D}' +
            '\\x{3297}\\x{3299}\\x{1F000}-\\x{1F1E5}\\x{1F200}-\\x{1FAFF}]\\x{FE0F}?[\\x{1F3FB}-\\x{1F3FF}]?[\\x{E0020}-\\x{E007F}]*'

    /** A single emoji: a flag, a keycap, or symbols joined into one picture. Java 17 has no property for it. */
    static final String EMOJI = '[\\x{1F1E6}-\\x{1F1FF}]{2}|[0-9#*]\\x{FE0F}?\\x{20E3}|' +
            EMOJI_PART + '(?:\\x{200D}' + EMOJI_PART + ')*'
}
