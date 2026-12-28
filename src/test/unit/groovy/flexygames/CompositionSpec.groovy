package flexygames

import grails.testing.gorm.DomainUnitTest
import spock.lang.Specification

class CompositionSpec extends Specification implements DomainUnitTest<Composition> {

    void "4 against 4 places two lines of two on each half"() {
        when:
        List<List<Integer>> spots = Composition.spotsFor(4)

        then:
        spots.size() == 8
        spots.findAll { it[2] == 0 } == [[333, 870, 0], [666, 870, 0], [333, 590, 0], [666, 590, 0]]
        spots.findAll { it[2] == 1 }.every { it[1] < 500 }
        spots.findAll { it[2] == 1 }.collect { it[0] }.containsAll([667, 334])
    }

    void "an official match keeps only the spots of team A"() {
        expect:
        new Composition(playersPerTeam: 4, singleTeam: true).spots.every { it[2] == 0 }
        new Composition(playersPerTeam: 4, singleTeam: true).spots.size() == 4
        new Composition(playersPerTeam: 4, singleTeam: false).spots.size() == 8
    }

    void "the sub-team follows the spot, and an official match is always team A"() {
        given:
        Composition training = new Composition(playersPerTeam: 4, singleTeam: false)
        Composition match = new Composition(playersPerTeam: 4, singleTeam: true)
        Composition free = new Composition(singleTeam: false)

        expect:
        training.teamAFor(333, 870)
        !training.teamAFor(667, 130)
        match.teamAFor(667, 130)
        free.teamAFor(400, 500)
        !free.teamAFor(400, 499)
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
        composition.presentItems() == [onPitch, leftover]
        composition.placedItems() == [onPitch]
        composition.benchPlayers() == []
    }
}
