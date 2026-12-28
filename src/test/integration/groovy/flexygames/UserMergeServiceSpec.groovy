package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import org.apache.shiro.crypto.hash.Sha512Hash
import spock.lang.Specification

@Integration
@Rollback
class UserMergeServiceSpec extends Specification {

    UserMergeService userMergeService

    void "a login or an identifier finds the player"() {
        given:
        User player = user('mergeLookup')

        expect:
        userMergeService.resolvePlayer(player.username).id == player.id
        userMergeService.resolvePlayer(player.username.toUpperCase()).id == player.id
        userMergeService.resolvePlayer(player.id as String).id == player.id
        userMergeService.resolvePlayer('missing-merge-player') == null
        userMergeService.resolvePlayer('  ') == null
    }

    void "history moves to the kept account and the duplicate is deleted"() {
        given:
        User keep = user('mergeKeep')
        User absorb = user('mergeAbsorb')
        Session sessionA = Session.list(max: 2, sort: 'id')[0]
        Session sessionB = Session.list(max: 2, sort: 'id')[1]
        participate(keep, sessionA, Participation.Status.REQUESTED)
        participate(absorb, sessionA, Participation.Status.DONE_GOOD)
        participate(absorb, sessionB, Participation.Status.DONE_LATE)
        new SessionComment(user: absorb, session: sessionB, date: new Date(), text: 'from duplicate')
                .save(failOnError: true, flush: true)
        User other = User.findByUsername('user3')
        new Vote(user: absorb, player: other, session: sessionB, score: 3).save(failOnError: true, flush: true)
        Long absorbId = absorb.id
        User admin = User.findByUsername('turman')

        when:
        User merged = userMergeService.merge(keep, absorb, admin)

        then:
        merged.id == keep.id
        User.get(absorbId) == null
        User.findByUsername('mergeAbsorb') == null
        Participation.findByPlayerAndSession(keep, sessionA).statusCode == Participation.Status.DONE_GOOD.code
        Participation.findByPlayerAndSession(keep, sessionB).statusCode == Participation.Status.DONE_LATE.code
        SessionComment.findByUserAndSession(keep, sessionB).text == 'from duplicate'
        Vote.findByUserAndSessionAndScore(keep, sessionB, 3).player.username == 'user3'
        User.get(keep.id).participationCounter == 2
        User.get(keep.id).commentCounter >= 1
    }

    void "reactions move to the kept account, once when both chose the same emoji"() {
        given:
        User keep = user('mergeKeepReact')
        User absorb = user('mergeAbsorbReact')
        SessionComment comment = new SessionComment(user: absorb, session: Session.list(max: 1)[0], date: new Date(), text: 'React')
                .save(failOnError: true, flush: true)
        [[keep, '👍'], [absorb, '👍'], [absorb, '⚽']].each { User player, String emoji ->
            new SessionCommentReaction(comment: comment, user: player, emoji: emoji).save(failOnError: true, flush: true)
        }

        when:
        userMergeService.merge(keep, absorb, User.findByUsername('turman'))

        then:
        SessionCommentReaction.list()*.user*.username.unique() == ['mergeKeepReact']
        SessionCommentReaction.list()*.emoji as Set == ['👍', '⚽'] as Set
        SessionCommentReaction.count() == 2
    }

    void "when both played the same session the kept account keeps its own stronger status"() {
        given:
        User keep = user('mergeKeepStrong')
        User absorb = user('mergeAbsorbWeak')
        Session session = Session.list(max: 1)[0]
        participate(keep, session, Participation.Status.DONE_GOOD)
        participate(absorb, session, Participation.Status.AVAILABLE)
        User admin = User.findByUsername('turman')

        when:
        userMergeService.merge(keep, absorb, admin)

        then:
        Participation.findAllBySession(session).findAll { it.player.username in ['mergeKeepStrong', 'mergeAbsorbWeak'] }.size() == 1
        Participation.findByPlayerAndSession(User.findByUsername('mergeKeepStrong'), session).statusCode == Participation.Status.DONE_GOOD.code
        User.findByUsername('mergeAbsorbWeak') == null
    }

    void "a membership the kept account does not have is transferred"() {
        given:
        User keep = user('mergeKeepTeam')
        User absorb = user('mergeAbsorbTeam')
        Team other = Team.findByName('ASAS Volleyball Team')
        new Membership(user: absorb, team: other, manager: true, regularForTraining: true, regularForCompetition: false)
                .save(failOnError: true, flush: true)
        User admin = User.findByUsername('turman')

        when:
        userMergeService.merge(keep, absorb, admin)

        then:
        Membership.findByUserAndTeam(User.findByUsername('mergeKeepTeam'), other).manager
        User.findByUsername('mergeAbsorbTeam') == null
    }

    void "preview lists a session both accounts joined"() {
        given:
        User keep = user('mergePreviewKeep')
        User absorb = user('mergePreviewAbsorb')
        Session session = Session.list(max: 1)[0]
        participate(keep, session, Participation.Status.REQUESTED)
        participate(absorb, session, Participation.Status.AVAILABLE)

        when:
        Map preview = userMergeService.preview(keep, absorb, User.findByUsername('turman'))

        then:
        preview.conflicts.size() == 1
        preview.conflicts[0].keptStatus == Participation.Status.AVAILABLE.code
        preview.absorbParticipations == 1
    }

    void "guest accounts, the same player, the current account and a lone administrator are refused"() {
        given:
        User keep = user('mergeRefuseKeep')
        User guest = User.findByUsername('Guest01')
        User admin = User.findByUsername('turman')
        User otherAdmin = user('mergeRefuseAdmin')
        otherAdmin.addToRoles(Role.findByName('Administrator'))
        otherAdmin.save(failOnError: true, flush: true)

        when:
        userMergeService.merge(keep, keep, admin)

        then:
        thrown(UserMergeService.MergeRejected)

        when:
        userMergeService.merge(keep, guest, admin)

        then:
        thrown(UserMergeService.MergeRejected)

        when:
        userMergeService.merge(keep, admin, admin)

        then:
        thrown(UserMergeService.MergeRejected)

        when:
        userMergeService.merge(keep, otherAdmin, admin)

        then:
        thrown(UserMergeService.MergeRejected)
    }

    private User user(String username) {
        User created = new User(
                username: username,
                passwordHash: new Sha512Hash('gluar').toHex(),
                registrationDate: new Date(),
                email: "${username}@example.com")
        created.addToRoles(Role.findByName('Player'))
        created.addToMemberships(new Membership(
                user: created,
                team: Team.findByName('ASAS UrbanFoot Team'),
                manager: false,
                regularForTraining: true,
                regularForCompetition: false))
        created.save(failOnError: true, flush: true)
    }

    private void participate(User player, Session session, Participation.Status status) {
        new Participation(player: player, session: session, statusCode: status.code, lastUpdate: new Date())
                .save(failOnError: true, flush: true)
    }
}
