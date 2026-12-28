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
}
