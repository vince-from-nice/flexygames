package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import spock.lang.Specification

@Integration
@Rollback
class CommentReactionSpec extends Specification {

    ForumService forumService

    void "a second tap on the same emoji removes the reaction"() {
        given:
        SessionComment comment = comment()

        expect:
        forumService.toggleReaction(player('user1'), comment, '👍')
        SessionCommentReaction.countByComment(comment) == 1
        !forumService.toggleReaction(player('user1'), comment, '👍')
        SessionCommentReaction.countByComment(comment) == 0
    }

    void "reactions are grouped by emoji, in the order of the first one"() {
        given:
        SessionComment comment = comment()
        forumService.toggleReaction(player('user1'), comment, '👍')
        forumService.toggleReaction(player('user1'), comment, '⚽')
        forumService.toggleReaction(player('user2'), comment, '👍')

        when:
        Map<String, List<User>> groups = comment.groupPlayersByEmoji()

        then:
        groups.keySet() as List == ['👍', '⚽']
        groups['👍']*.username == ['user1', 'user2']
        groups['⚽']*.username == ['user1']
    }

    void "a player removes only his own reaction"() {
        given:
        SessionComment comment = comment()
        forumService.toggleReaction(player('user1'), comment, '👍')
        forumService.toggleReaction(player('user2'), comment, '👍')

        when:
        forumService.toggleReaction(player('user2'), comment, '👍')

        then:
        SessionCommentReaction.findAllByComment(comment)*.user*.username == ['user1']
    }

    void "the emoji #emoji is accepted"() {
        given:
        SessionComment comment = comment()

        expect:
        forumService.toggleReaction(player('user1'), comment, emoji)

        where:
        emoji << ['❤️', '👍🏽', '🇫🇷', '1️⃣', '👨‍👩‍👧‍👦', '🏴󠁧󠁢󠁥󠁮󠁧󠁿', '🫡', '©️']
    }

    void "the text '#text' is not a reaction"() {
        given:
        SessionComment comment = comment()

        when:
        forumService.toggleReaction(player('user1'), comment, text)

        then:
        Exception refused = thrown()
        refused.message == 'Only an emoji can be used as a reaction.'
        SessionCommentReaction.countByComment(comment) == 0

        where:
        text << [null, '', 'ok', '1', '👍👍', '<b>👍</b>', '👍' + '\u200D👍' * 30]
    }

    void "a player puts at most 10 different emojis on a comment, and can still remove one"() {
        given:
        SessionComment comment = comment()
        List<String> emojis = ['😀', '😁', '😂', '😃', '😄', '😅', '😆', '😇', '😈', '😉']
        emojis.each { forumService.toggleReaction(player('user1'), comment, it) }

        when:
        forumService.toggleReaction(player('user1'), comment, '😊')

        then:
        Exception refused = thrown()
        refused.message == 'You can put at most 10 different emojis on a comment.'
        !forumService.toggleReaction(player('user1'), comment, '😀')
        SessionCommentReaction.countByComment(comment) == 9
    }

    void "deleting a comment deletes its reactions and leaves the comment count to the comments"() {
        given:
        SessionComment comment = comment()
        Integer commentsBefore = player('user2').commentCounter
        forumService.toggleReaction(player('user2'), comment, '👍')

        when:
        forumService.deleteSessionComment(player('user1'), comment)
        SessionComment.withSession { it.flush() }

        then:
        SessionCommentReaction.count() == 0
        player('user2').commentCounter == commentsBefore
    }

    void "deleting a session deletes the reactions to its comments"() {
        given:
        Session source = Session.list(max: 1, sort: 'id')[0]
        Session session = new Session(date: new Date(), type: source.type, group: source.group, playground: source.playground)
                .save(failOnError: true, flush: true)
        SessionComment comment = comment(session)
        forumService.toggleReaction(player('user2'), comment, '👍')
        SessionComment.withSession { it.flush(); it.clear() }

        when:
        Session.get(session.id).delete(flush: true, failOnError: true)

        then:
        SessionCommentReaction.count() == 0
    }

    private static User player(String username) {
        User.findByUsername(username)
    }

    private static SessionComment comment(Session session = Session.list(max: 1, sort: 'id')[0]) {
        new SessionComment(user: player('user1'), session: session, date: new Date(), text: 'Kick-off at 7?')
                .save(failOnError: true, flush: true)
    }
}
