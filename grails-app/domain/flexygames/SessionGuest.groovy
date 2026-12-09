package flexygames

/** A person without an account that a player brings to a session (a "+1"). */
class SessionGuest implements Comparable<SessionGuest> {

    String name
    Date creation

    static final NAME_MAX_SIZE = 40

    static belongsTo = [session: Session, invitedBy: User]

    static constraints = {
        name(blank: false, maxSize: NAME_MAX_SIZE)
        creation()
    }

    boolean isRemovableBy(User someone) {
        someone != null && (someone.id == invitedBy.id || session.isManagedBy(someone.username))
    }

    @Override
    int compareTo(SessionGuest o) {
        int byDate = creation <=> o.creation
        byDate != 0 ? byDate : (id <=> o.id)
    }
}
