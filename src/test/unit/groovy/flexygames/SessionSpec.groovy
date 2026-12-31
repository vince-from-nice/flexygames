package flexygames

import spock.lang.Specification

class SessionSpec extends Specification {

    void "approved participants can keep or drop the extra pitch"() {
        given:
        Date now = new Date()
        User main = new User(username: 'main')
        User extra = new User(username: 'extra')
        User present = new User(username: 'present')
        User available = new User(username: 'available')
        Session session = new Session()
        session.participations = [
                new Participation(player: main, statusCode: Participation.Status.APPROVED.code, lastUpdate: now),
                new Participation(player: extra, statusCode: Participation.Status.APPROVED_EXTRA.code, lastUpdate: now),
                new Participation(player: present, statusCode: Participation.Status.DONE_GOOD.code, lastUpdate: now),
                new Participation(player: available, statusCode: Participation.Status.AVAILABLE.code, lastUpdate: now)
        ] as TreeSet

        expect:
        session.approvedParticipants*.username as Set == ['main', 'extra', 'present'] as Set
        session.getApprovedParticipants(false)*.username as Set == ['main', 'present'] as Set
        session.availableParticipants*.username as Set == ['main', 'extra', 'present', 'available'] as Set
        session.effectiveParticipants*.username == ['present']
    }
}
