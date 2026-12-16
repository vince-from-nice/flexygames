package flexygames

import grails.testing.gorm.DomainUnitTest
import spock.lang.Specification

class SessionRoundSpec extends Specification implements DomainUnitTest<SessionRound> {

    void "football and handball count goals, the other sports count points"() {
        expect:
        new GameType(name: 'Football').countsGoals()
        new GameType(name: 'Handball').countsGoals()
        !new GameType(name: 'Volleyball').countsGoals()
        !new GameType(name: 'Basketball').countsGoals()
        !new GameType(name: 'Squash').countsGoals()
    }

    void "a scoresheet copies the placed players and the names of a line-up"() {
        given:
        User anne = new User(username: 'anne')
        User bruno = new User(username: 'bruno')
        User camille = new User(username: 'camille')
        anne.id = 1L
        bruno.id = 2L
        camille.id = 3L
        Composition lineup = new Composition(teamAName: 'Equipe "rouge"', teamBName: 'Equipe "bleu"', singleTeam: false)
        lineup.items = [
                new CompositionItem(player: anne, x: 400, y: 700, teamA: true),
                new CompositionItem(player: bruno, x: 400, y: 200, teamA: false),
                new CompositionItem(player: camille, x: 0, y: 0, teamA: true)
        ]
        SessionRound round = new SessionRound()

        when:
        round.fillFromLineup(lineup, [anne, bruno, camille])

        then:
        round.teamAName == 'Equipe "rouge"'
        round.teamBName == 'Equipe "bleu"'
        anne in round.playersForTeamA
        bruno in round.playersForTeamB
        !(camille in round.playersForTeamA)
        !(camille in round.playersForTeamB)
    }

    void "an official match puts every placed player on team A"() {
        given:
        User anne = new User(username: 'anne')
        anne.id = 1L
        Composition lineup = new Composition(teamAName: 'Nous', teamBName: 'Eux', singleTeam: true)
        lineup.items = [new CompositionItem(player: anne, x: 400, y: 200, teamA: false)]
        SessionRound round = new SessionRound()

        when:
        round.fillFromLineup(lineup, [anne])

        then:
        anne in round.playersForTeamA
        (round.playersForTeamB ?: []).empty
        round.teamBName == 'Eux'
    }

    void "without a line-up everyone starts on team A"() {
        given:
        User anne = new User(username: 'anne')
        SessionRound round = new SessionRound()

        when:
        round.fillFromLineup(null, [anne])

        then:
        anne in round.playersForTeamA
    }
}
