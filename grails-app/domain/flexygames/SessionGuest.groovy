package flexygames

/** A person without an account that a player brings to a session (a "+1"). */
class SessionGuest implements Comparable<SessionGuest> {

    String name
    Date creation
    String statusCode = Participation.Status.AVAILABLE.code

    static final NAME_MAX_SIZE = 40

    /** A guest arrives available; a manager accepts the guest, puts the guest on the waiting list or removes the guest. */
    static final List<String> STATUSES = [Participation.Status.AVAILABLE, Participation.Status.APPROVED,
                                          Participation.Status.WAITING_LIST, Participation.Status.REMOVED]*.code

    static belongsTo = [session: Session, invitedBy: User]

    static constraints = {
        name(blank: false, maxSize: NAME_MAX_SIZE)
        creation()
        statusCode(inList: STATUSES)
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
