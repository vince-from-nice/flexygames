package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import spock.lang.Specification

@Integration
@Rollback
class VotingServiceSpec extends Specification {

    VotingService votingService

    void "session votes are ranked highest first, and the current user choices are filled in"() {
        given:
        Session session = Session.list(max: 1)[0]
        User voter = User.findByUsername('turman')
        User best = User.findByUsername('user1')
        User worst = User.findByUsername('user2')
        Vote.findAllBySession(session)*.delete(flush: true)
        [voter, best, worst].each { User player ->
            Participation participation = Participation.findByPlayerAndSession(player, session)
            if (!participation) {
                participation = new Participation(player: player, session: session, lastUpdate: new Date(), lastUpdater: 'turman')
            }
            participation.statusCode = Participation.Status.DONE_GOOD.code
            participation.save(failOnError: true)
        }
        new Vote(session: session, user: voter, player: best, score: 3).save(failOnError: true, flush: true)
        new Vote(session: session, user: voter, player: worst, score: -3).save(failOnError: true, flush: true)

        when:
        Map voteData = votingService.prepareSessionVotes(session, voter)

        then:
        voteData.participantsByScore.first() == best
        voteData.participantsByScore.last() == worst
        best.scoreInCurrentSession == 3
        worst.scoreInCurrentSession == -3
        voteData.currentVotes.firstPositive == best
        voteData.currentVotes.firstNegative == worst
        voteData.currentVotes.secondPositive == null
    }
}
