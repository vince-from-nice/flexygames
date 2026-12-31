package flexygames

import spock.lang.Specification

class UserStatsServiceSpec extends Specification {

    UserStatsService service = new UserStatsService()

    void "marking an accepted player present increments only the effective participation counter"() {
        given:
        User player = new User(participationCounter: 4, absenceCounter: 1)
        Participation participation = new Participation(
                player: player,
                statusCode: Participation.Status.DONE_GOOD.code,
                session: new Session(date: new Date()))

        when:
        service.adjustUserCounters(player, Participation.Status.APPROVED.code, participation)

        then:
        player.participationCounter == 5
        player.absenceCounter == 1
    }

    void "an extra-pitch acceptance counts as an effective participation too"() {
        given:
        User player = new User(participationCounter: 0)
        Participation participation = new Participation(statusCode: Participation.Status.DONE_GOOD.code, session: new Session(date: new Date()))

        when:
        service.adjustUserCounters(player, Participation.Status.APPROVED_EXTRA.code, participation)

        then:
        player.participationCounter == 1
    }

    void "deleting a session reverses the counters that its participations and comments contributed"() {
        given:
        User present = new User(username: 'present', participationCounter: 3, absenceCounter: 1, delayCounter: 0, gateCrashCounter: 0, waitingListCounter: 0, commentCounter: 4)
        User late = new User(username: 'late', participationCounter: 2, delayCounter: 2, commentCounter: 1)
        User gateCrash = new User(username: 'gateCrash', participationCounter: 5, gateCrashCounter: 1)
        User absent = new User(username: 'absent', participationCounter: 8, absenceCounter: 3)
        User waiting = new User(username: 'waiting', participationCounter: 1, waitingListCounter: 2)
        User approved = new User(username: 'approved', participationCounter: 4, absenceCounter: 0)
        Date now = new Date()
        Session session = new Session()
        session.participations = [
                new Participation(player: present, statusCode: Participation.Status.DONE_GOOD.code, lastUpdate: now),
                new Participation(player: late, statusCode: Participation.Status.DONE_LATE.code, lastUpdate: now),
                new Participation(player: gateCrash, statusCode: Participation.Status.DONE_BAD.code, lastUpdate: now),
                new Participation(player: absent, statusCode: Participation.Status.UNDONE.code, lastUpdate: now),
                new Participation(player: waiting, statusCode: Participation.Status.WAITING_LIST.code, lastUpdate: now),
                new Participation(player: approved, statusCode: Participation.Status.APPROVED.code, lastUpdate: now)
        ] as TreeSet
        session.comments = [
                new SessionComment(user: present, date: now),
                new SessionComment(user: present, date: now - 1),
                new SessionComment(user: late, date: now - 2)
        ] as TreeSet

        when:
        service.decrementCountersForDeletedSession(session)

        then:
        present.participationCounter == 2
        present.commentCounter == 2
        late.participationCounter == 1
        late.delayCounter == 1
        late.commentCounter == 0
        gateCrash.participationCounter == 4
        gateCrash.gateCrashCounter == 0
        absent.participationCounter == 8
        absent.absenceCounter == 2
        waiting.participationCounter == 1
        waiting.waitingListCounter == 1
        approved.participationCounter == 4
        approved.absenceCounter == 0
    }
}
