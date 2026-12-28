package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import org.springframework.beans.factory.annotation.Autowired
import spock.lang.Specification

@Integration
@Rollback
class CommentMentionSpec extends Specification {

    ForumService forumService
    NotificationService notificationService

    @Autowired
    MailerService mailerService
    @Autowired
    WebPushService webPushService

    List mails = []
    List pushes = []

    void setup() {
        // Records what would leave the site; the rest of the services is the real one
        notificationService.mailerService = [mail: { addresses, title, body, locale = null ->
            mails << [to: addresses as Set, title: title, body: body]
        }]
        notificationService.webPushService = [
                notifyUsers   : { users, title, body, url, urgent = false -> pushes << [to: users*.username as Set, title: title, url: url] },
                subscribedIds : { users -> webPushService.subscribedIds(users) }
        ]
        SessionWatcher.list()*.delete(flush: true)
    }

    void cleanup() {
        notificationService.mailerService = mailerService
        notificationService.webPushService = webPushService
    }

    void "a mentioned player with push on gets a push and no mail"() {
        given:
        subscribe('user2')

        when:
        SessionComment comment = post('Hello @user2, are you in?')

        then:
        mails.isEmpty()
        pushes*.to == [['user2'] as Set]
        pushes[0].title.contains('user1')
        pushes[0].url.endsWith("/session/show/${comment.session.id}#comment${comment.id}")
    }

    void "a mentioned player without any push subscription gets a mail with the comment"() {
        when:
        post('Hello @user2, are you in?')

        then:
        mails*.to == [[player('user2').email] as Set]
        mails[0].body.contains('Hello @user2, are you in?')
    }

    void "a subscribed player who turned push off gets a mail, and one who turned both off gets nothing"() {
        given:
        subscribe('user2')
        subscribe('user3')
        player('user2').notifyByPush = false
        player('user3').notifyByPush = false
        player('user3').notifyByEmail = false

        when:
        post('@user2 @user3')

        then:
        mails*.to == [[player('user2').email] as Set]
        pushes.isEmpty()
    }

    void "a watcher who is mentioned is told once, the other watchers as before"() {
        given:
        ['user2', 'user3'].each { new SessionWatcher(user: player(it), session: session()).save(failOnError: true, flush: true) }

        when:
        post('@user2 bring the ball')

        then:
        mails*.to as Set == [[player('user2').email] as Set, [player('user3').email] as Set] as Set
    }

    void "the author, a guest and an unknown name are never told"() {
        when:
        post('@user1 @Guest01 @nobodyHere mail@user2.org https://example.org/@user2')

        then:
        mails.isEmpty()
        pushes.isEmpty()
    }

    void "editing a comment tells only the players added to it"() {
        given:
        SessionComment comment = post('@user2')
        mails.clear()

        when:
        forumService.editSessionComment(player('user1'), comment, '@user2 and @USER3')

        then:
        mails*.to == [[player('user3').email] as Set]
    }

    void "one comment tells at most 20 players"() {
        given:
        List<User> crowd = (1..25).collect { user("crowd${it}") }

        when:
        post(crowd.collect { '@' + it.username }.join(' '))

        then:
        mails*.to.flatten().size() == 20
    }

    void "a mention is shown as a link to the player, an unknown name stays text"() {
        given:
        SessionComment comment = post('Hi @User2 and @nobodyHere')

        when:
        forumService.enhanceText(comment)

        then:
        comment.enhancedText == "Hi <a href=\"/player/show/${player('user2').id}\" class=\"mention\">@User2</a> and @nobodyHere"
        comment.text == 'Hi @User2 and @nobodyHere'
    }

    void "a mention of the reader stands out, the others do not"() {
        given:
        SessionComment comment = post('@user2 and @user3')

        when:
        forumService.enhanceText(comment, player('user3'))

        then:
        comment.enhancedText.contains('class="mention">@user2<')
        comment.enhancedText.contains('class="mention mention--me">@user3<')
    }

    private SessionComment post(String text) {
        SessionComment comment = forumService.postSessionComment(player('user1'), session(), text)
        SessionComment.withSession { it.flush() }
        comment
    }

    private static void subscribe(String username) {
        new PushSubscription(user: player(username), endpoint: "https://push.example.org/${username}", p256dh: 'key', auth: 'auth')
                .save(failOnError: true, flush: true)
    }

    private static User user(String username) {
        User created = new User(username: username, passwordHash: 'none', registrationDate: new Date(), email: "${username}@example.com")
        created.addToRoles(Role.findByName('Player'))
        created.save(failOnError: true, flush: true)
    }

    private static User player(String username) {
        User.findByUsername(username)
    }

    private static Session session() {
        Session.list(max: 1, sort: 'id')[0]
    }
}
