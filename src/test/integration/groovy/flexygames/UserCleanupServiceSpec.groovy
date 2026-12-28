package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import org.apache.shiro.crypto.hash.Sha512Hash
import spock.lang.Specification

@Integration
@Rollback
class UserCleanupServiceSpec extends Specification {

    UserCleanupService userCleanupService

    void "an old account that never attended a session is listed, a player who did is kept"() {
        given:
        User neverPlayed = oldUser('inactiveNever')
        User present = oldUser('inactivePresent')
        User absent = oldUser('inactiveAbsent')
        User late = oldUser('inactiveLate')
        User crashed = oldUser('inactiveCrash')
        User approvedOnly = oldUser('inactiveApproved')
        Session session = Session.list(max: 1)[0]
        participate(present, session, Participation.Status.DONE_GOOD)
        participate(absent, session, Participation.Status.UNDONE)
        participate(late, session, Participation.Status.DONE_LATE)
        participate(crashed, session, Participation.Status.DONE_BAD)
        participate(approvedOnly, session, Participation.Status.APPROVED)

        when:
        List<String> names = userCleanupService.findInactiveUsers(12)*.username

        then:
        names.contains('inactiveNever')
        names.contains('inactiveApproved')
        !names.contains('inactivePresent')
        !names.contains('inactiveAbsent')
        !names.contains('inactiveLate')
        !names.contains('inactiveCrash')
    }

    void "a freshly created account is kept even if it never played"() {
        given:
        User recent = user('inactiveRecent', new Date())

        expect:
        !userCleanupService.findInactiveUsers(12)*.username.contains('inactiveRecent')
        recent.id
    }

    void "guest accounts and administrators are kept"() {
        given:
        User guest = User.findByUsername('Guest01')
        guest.registrationDate = yearsAgo(3)
        guest.save(failOnError: true, flush: true)
        User admin = oldUser('inactiveAdmin')
        admin.addToRoles(Role.findByName('Administrator'))
        admin.save(failOnError: true, flush: true)

        when:
        List<String> names = userCleanupService.findInactiveUsers(12)*.username

        then:
        !names.contains('Guest01')
        !names.contains('inactiveAdmin')
    }

    void "team managers and protected test accounts are kept"() {
        given:
        User manager = oldUser('inactiveManager', true)
        User kevin = oldUser('kevin')
        User grog = oldUser('Grog')

        when:
        List<String> names = userCleanupService.findInactiveUsers(12)*.username

        then:
        manager.id
        kevin.id
        grog.id
        !names.contains('inactiveManager')
        !names.contains('kevin')
        !names.contains('Grog')
    }

    void "the current administrator is never listed"() {
        given:
        User current = oldUser('inactiveSelf')

        expect:
        userCleanupService.findInactiveUsers(12)*.username.contains('inactiveSelf')
        !userCleanupService.findInactiveUsers(12, current)*.username.contains('inactiveSelf')
    }

    void "deletion removes the inactive account and its membership, and leaves a player who attended"() {
        given:
        User neverPlayed = oldUser('inactiveDelete')
        User present = oldUser('inactiveKeep')
        User manager = oldUser('inactiveKeepManager', true)
        User kevin = oldUser('kevin')
        User grog = oldUser('Grog')
        Session session = Session.list(max: 1)[0]
        participate(present, session, Participation.Status.DONE_GOOD)
        Long membershipId = neverPlayed.memberships.first().id
        User admin = User.findByUsername('turman')

        when:
        int deleted = userCleanupService.deleteInactiveUsers(12, admin)

        then:
        deleted >= 1
        User.findByUsername('inactiveDelete') == null
        Membership.get(membershipId) == null
        User.findByUsername('inactiveKeep') != null
        User.findByUsername('inactiveKeepManager') != null
        User.findByUsername('kevin') != null
        User.findByUsername('Grog') != null
        User.findByUsername('turman') != null
        User.findByUsername('Guest01') != null
        manager.id
        kevin.id
        grog.id
    }

    void "deletion removes the reactions of the account and the reactions to its comments"() {
        given:
        User inactive = oldUser('inactiveReact')
        User active = User.findByUsername('user1')
        Session session = Session.list(max: 1)[0]
        SessionComment own = new SessionComment(user: inactive, session: session, date: new Date(), text: 'Mine')
                .save(failOnError: true, flush: true)
        SessionComment other = new SessionComment(user: active, session: session, date: new Date(), text: 'Not mine')
                .save(failOnError: true, flush: true)
        new SessionCommentReaction(comment: own, user: active, emoji: '👍').save(failOnError: true, flush: true)
        new SessionCommentReaction(comment: other, user: inactive, emoji: '👍').save(failOnError: true, flush: true)
        new SessionCommentReaction(comment: other, user: active, emoji: '⚽').save(failOnError: true, flush: true)

        when:
        userCleanupService.deleteInactiveUsers(12, User.findByUsername('turman'))

        then:
        User.findByUsername('inactiveReact') == null
        SessionCommentReaction.list()*.emoji == ['⚽']
    }

    private User oldUser(String username, boolean manager = false) {
        user(username, yearsAgo(3), manager)
    }

    private User user(String username, Date registrationDate, boolean manager = false) {
        User created = new User(
                username: username,
                passwordHash: new Sha512Hash('gluar').toHex(),
                registrationDate: registrationDate,
                email: "${username}@example.com")
        created.addToRoles(Role.findByName('Player'))
        created.addToMemberships(new Membership(
                user: created,
                team: Team.findByName('ASAS UrbanFoot Team'),
                manager: manager,
                regularForTraining: true,
                regularForCompetition: false))
        created.save(failOnError: true, flush: true)
    }

    private void participate(User player, Session session, Participation.Status status) {
        new Participation(player: player, session: session, statusCode: status.code, lastUpdate: new Date())
                .save(failOnError: true, flush: true)
    }

    private static Date yearsAgo(int years) {
        Calendar calendar = Calendar.instance
        calendar.add(Calendar.YEAR, -years)
        calendar.time
    }
}
