package flexygames

class SessionComment implements Comparable<SessionComment> {
    
    Date date
    Date lastEdit
    String text
    String enhancedText
    
    static belongsTo = [user: User, session: Session]

    static transients = ['enhancedText']
    
    static constraints = {
        user()
        session()
        date()
        lastEdit(nullable: true)
        text(blank:false, maxSize:10000)
    }

    boolean isEditableBy(User someone) {
        someone != null && someone.id == user.id
    }

    @Override
    int compareTo(SessionComment o) {
        return - date.compareTo(o.date)
    }
}
