package flexygames

import org.springframework.context.MessageSource
import org.springframework.context.MessageSourceResolvable
import spock.lang.Specification

class NotificationServiceSpec extends Specification {

    void "a player who turned a channel off is left out of it"() {
        given:
        def mailed = []
        def pushed = []
        NotificationService service = service(mailed, pushed)
        User emailOnly = new User(username: 'mail', email: 'mail@flexygames.test', notifyByEmail: true, notifyByPush: false)
        User pushOnly = new User(username: 'push', email: 'push@flexygames.test', notifyByEmail: false, notifyByPush: true)
        User both = new User(username: 'both', email: 'both@flexygames.test', notifyByEmail: null, notifyByPush: null)
        User neither = new User(username: 'none', email: 'none@flexygames.test', notifyByEmail: false, notifyByPush: false)

        when:
        int count = service.notify(
                users: [emailOnly, pushOnly, both, neither],
                url: '/session/show/4',
                title: 'notification.title',
                body: 'notification.body',
                urgent: true)

        then:
        count == 2
        mailed*.addresses == [['mail@flexygames.test', 'both@flexygames.test']]
        mailed*.title == ['fr:notification.title']
        mailed*.body == ['fr:notification.body<br><br>fr:mail.detailsLink:http://localhost/session/show/4']
        pushed == [[users: ['push', 'both'], title: 'fr:notification.title', body: 'fr:notification.body', url: 'http://localhost/session/show/4', urgent: true]]
    }

    void "a comment mails the watchers with the comment and pushes them without it"() {
        given:
        def mailed = []
        def pushed = []
        NotificationService service = service(mailed, pushed)
        User mailWatcher = new User(username: 'mailWatcher', email: 'mail@flexygames.test')
        User pushWatcher = new User(username: 'pushWatcher', email: 'push@flexygames.test', notifyByEmail: false)

        when:
        int count = service.notify(
                users: [mailWatcher, pushWatcher],
                url: '/session/show/4',
                title: 'notification.comment.title',
                titleArgs: [user: 'author'],
                body: 'notification.comment.body',
                bodyArgs: [user: 'author', sessionName: 'Match'],
                bodyForMail: 'notification.comment.mailBody',
                bodyForMailArgs: [user: 'author', sessionName: 'Match', comment: 'Hello'])

        then:
        count == 1
        mailed*.addresses == [['mail@flexygames.test']]
        mailed*.body == ['fr:notification.comment.mailBody:author:Match:Hello<br><br>fr:mail.detailsLink:http://localhost/session/show/4']
        pushed == [[users: ['mailWatcher', 'pushWatcher'], title: 'fr:notification.comment.title:author', body: 'fr:notification.comment.body:author:Match', url: 'http://localhost/session/show/4', urgent: false]]
    }

    void "with mailOnlyWithoutPush, a mail replaces the push of a player who has no working push"() {
        given:
        def mailed = []
        def pushed = []
        NotificationService service = service(mailed, pushed, [1L, 3L])
        User subscribed = new User(username: 'subscribed', email: 'subscribed@flexygames.test')
        subscribed.id = 1L
        User neverSubscribed = new User(username: 'never', email: 'never@flexygames.test')
        neverSubscribed.id = 2L
        User pushOff = new User(username: 'off', email: 'off@flexygames.test', notifyByPush: false)
        pushOff.id = 3L

        when:
        int count = service.notify(
                users: [subscribed, neverSubscribed, pushOff],
                url: '/session/show/4',
                title: 'notification.title',
                body: 'notification.body',
                mailOnlyWithoutPush: true)

        then:
        count == 2
        mailed*.addresses == [['never@flexygames.test', 'off@flexygames.test']]
        pushed*.users == [['subscribed']]
    }

    void "each language receives its own mail and push"() {
        given:
        def mailed = []
        def pushed = []
        NotificationService service = service(mailed, pushed)
        User french = new User(username: 'lea', email: 'lea@flexygames.test', language: 'fr')
        User english = new User(username: 'sam', email: 'sam@flexygames.test', language: 'en')

        when:
        int count = service.notify(
                users: [french, english],
                url: '/session/show/4',
                title: 'notification.status.title',
                titleArgs: [status: [message: 'participation.status.APPROVED']],
                body: 'notification.status.body',
                bodyArgs: [user: 'lea', status: [message: 'participation.status.APPROVED'], sessionName: 'Match'])

        then:
        count == 2
        mailed.collect { it.language }.sort() == ['en', 'fr']
        mailed.find { it.language == 'fr' }.title == 'fr:notification.status.title:fr:participation.status.APPROVED'
        mailed.find { it.language == 'en' }.title == 'en:notification.status.title:en:participation.status.APPROVED'
        pushed.collect { it.users }.flatten().sort() == ['lea', 'sam']
        pushed.find { it.users == ['lea'] }.title == 'fr:notification.status.title:fr:participation.status.APPROVED'
        pushed.find { it.users == ['sam'] }.title == 'en:notification.status.title:en:participation.status.APPROVED'
    }

    private NotificationService service(List mailed, List pushed, List subscribedIds = []) {
        NotificationService service = new NotificationService()
        service.grailsApplication = [config: [grails: [serverURL: 'http://localhost']]]
        Map patterns = [
                'mail.detailsLink'              : '{url}',
                'notification.comment.title'    : '{user}',
                'notification.comment.body'     : '{user}:{sessionName}',
                'notification.comment.mailBody' : '{user}:{sessionName}:{comment}',
                'notification.status.title'     : '{status}',
                'notification.status.body'      : '{user}:{status}:{sessionName}'
        ]
        service.messageSource = new MessageSource() {
            String getMessage(String code, Object[] args, String defaultMessage, Locale locale) {
                String pattern = patterns[code]
                locale.language + ':' + code + (pattern ? ':' + pattern : '')
            }
            String getMessage(String code, Object[] args, Locale locale) {
                getMessage(code, args, code, locale)
            }
            String getMessage(MessageSourceResolvable resolvable, Locale locale) {
                resolvable.codes ? resolvable.codes[0] : ''
            }
        }
        service.mailerService = [mail: { addresses, title, body, locale = null ->
            mailed << [addresses: addresses, title: title, body: body, language: locale?.language]
        }]
        service.webPushService = [
                subscribedIds: { users -> subscribedIds as Set },
                notifyUsers: { users, title, body, url, urgent = false ->
                    pushed << [users: users*.username, title: title, body: body, url: url, urgent: urgent]
                }
        ]
        service
    }
}
