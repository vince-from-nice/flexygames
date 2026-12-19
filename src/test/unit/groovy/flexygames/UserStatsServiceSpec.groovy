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
}
