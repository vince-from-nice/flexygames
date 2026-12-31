package flexygames

class SessionComment implements Comparable<SessionComment> {
    
    Date date
    Date lastEdit
    String text
    String enhancedText
    
    static belongsTo = [user: User, session: Session]

    static hasMany = [reactions: SessionCommentReaction]

    static transients = ['enhancedText']
    
    static constraints = {
        user()
        session()
        date()
        lastEdit(nullable: true)
        text(blank:false, maxSize:10000)
    }

    static mapping = {
        reactions lazy: true, batchSize: 50
    }

    boolean isEditableBy(User someone) {
        someone != null && someone.id == user.id
    }

    /** The players behind each emoji, both in the order they came. */
    Map<String, List<User>> groupPlayersByEmoji() {
        (reactions ?: []).sort(false) { it.id }.groupBy { it.emoji }.collectEntries { emoji, list -> [(emoji): list*.user] }
    }

    @Override
    int compareTo(SessionComment o) {
        return - date.compareTo(o.date)
    }
}
