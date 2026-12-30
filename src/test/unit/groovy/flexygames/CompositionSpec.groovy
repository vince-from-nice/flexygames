package flexygames

import grails.testing.gorm.DomainUnitTest
import spock.lang.Specification

class CompositionSpec extends Specification implements DomainUnitTest<Composition> {

    LineupService lineupService = new LineupService()

    void "4 against 4 places two lines of two on each half"() {
        when:
        List<List<Integer>> spots = LineupService.spotsFor(4)

        then:
        spots.size() == 8
        spots.findAll { it[2] == 0 } == [[333, 870, 0], [666, 870, 0], [333, 590, 0], [666, 590, 0]]
        spots.findAll { it[2] == 1 }.every { it[1] < 500 }
        spots.findAll { it[2] == 1 }.collect { it[0] }.containsAll([667, 334])
    }

    void "an official match keeps only the spots of team A"() {
        expect:
        lineupService.spots(new Composition(playersPerTeam: 4, singleTeam: true)).every { it[2] == 0 }
        lineupService.spots(new Composition(playersPerTeam: 4, singleTeam: true)).size() == 4
        lineupService.spots(new Composition(playersPerTeam: 4, singleTeam: false)).size() == 8
    }

    void "the sub-team follows the spot, and an official match is always team A"() {
        given:
        Composition training = new Composition(playersPerTeam: 4, singleTeam: false)
        Composition match = new Composition(playersPerTeam: 4, singleTeam: true)
        Composition free = new Composition(singleTeam: false)

        expect:
        lineupService.teamAFor(training, 333, 870)
        !lineupService.teamAFor(training, 667, 130)
        lineupService.teamAFor(match, 667, 130)
        lineupService.teamAFor(free, 400, 500)
        !lineupService.teamAFor(free, 400, 499)
    }

    void "a player saved before sub-teams stays with the half he stands on"() {
        expect:
        new CompositionItem(x: 400, y: 700).onTeamA
        !new CompositionItem(x: 400, y: 200).onTeamA
        new CompositionItem(x: 400, y: 200, teamA: true).onTeamA
        !new CompositionItem(x: 400, y: 800, teamA: false).onTeamA
    }

    void "a hole in the items list is skipped, and a player who is no longer eligible stays off the pitch"() {
        given:
        User anne = new User(username: 'anne')
        User bruno = new User(username: 'bruno')
        Session session = new Session()
        session.participations = new TreeSet([
                new Participation(player: anne, statusCode: Participation.Status.APPROVED.code, lastUpdate: new Date()),
                new Participation(player: bruno, statusCode: Participation.Status.DECLINED.code, lastUpdate: new Date())
        ])
        CompositionItem onPitch = new CompositionItem(player: anne, x: 400, y: 700)
        CompositionItem leftover = new CompositionItem(player: bruno, x: 400, y: 200)
        Composition composition = new Composition(session: session, field: 1)
        composition.items = [onPitch, null, leftover]

        expect:
        lineupService.presentItems(composition) == [onPitch, leftover]
        lineupService.placedItems(composition) == [onPitch]
        lineupService.benchPlayers(composition) == []
    }

    void "each pitch keeps the players accepted on it, plus those who already played"() {
        given:
        Date now = new Date()
        User main = new User(username: 'main')
        User extra = new User(username: 'extra')
        User present = new User(username: 'present')
        Session session = new Session()
        session.participations = [
                new Participation(player: main, statusCode: Participation.Status.APPROVED.code, lastUpdate: now),
                new Participation(player: extra, statusCode: Participation.Status.APPROVED_EXTRA.code, lastUpdate: now),
                new Participation(player: present, statusCode: Participation.Status.DONE_LATE.code, lastUpdate: now)
        ] as TreeSet

        expect:
        lineupService.eligiblePlayersFor(session, 1)*.username == ['main', 'present']
        lineupService.eligiblePlayersFor(session, 2)*.username == ['extra', 'present']
    }
}
