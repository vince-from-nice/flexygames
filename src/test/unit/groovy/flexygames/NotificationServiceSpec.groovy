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
                mailTitle: 'mail.title',
                mailBody: 'mail.body',
                pushTitle: 'push.title',
                pushBody: 'push.body',
                url: '/session/show/4',
                urgent: true)

        then:
        count == 2
        mailed*.addresses == [['mail@flexygames.test', 'both@flexygames.test']]
        mailed*.title == ['fr:mail.title']
        pushed == [[users: ['push', 'both'], title: 'fr:push.title', body: 'fr:push.body', url: 'http://localhost/session/show/4', urgent: true]]
    }

    void "a comment mails its author and pushes the other watchers"() {
        given:
        def mailed = []
        def pushed = []
        NotificationService service = service(mailed, pushed)
        User author = new User(username: 'author', email: 'author@flexygames.test')
        User watcher = new User(username: 'watcher', email: 'watcher@flexygames.test', notifyByEmail: false)

        when:
        int count = service.notify(
                users: [author, watcher],
                pushUsers: [watcher],
                mailTitle: 'mail.title',
                mailBody: 'mail.body',
                mailReplace: [BODY_STRING: 'Hello'],
                pushTitle: 'push.title',
                pushBodyText: 'Hello',
                url: '/session/show/4')

        then:
        count == 1
        mailed*.addresses == [['author@flexygames.test']]
        mailed*.body == ['fr:mail.body Hello']
        pushed == [[users: ['watcher'], title: 'fr:push.title', body: 'Hello', url: 'http://localhost/session/show/4', urgent: false]]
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
                mailTitle: 'mail.title',
                mailTitleArgs: [[message: 'participation.status.APPROVED']],
                mailBody: 'mail.body',
                pushTitle: 'push.title',
                pushBody: 'push.body',
                url: '/session/show/4')

        then:
        count == 2
        mailed.collect { it.language }.sort() == ['en', 'fr']
        mailed.find { it.language == 'fr' }.title == 'fr:mail.title:fr:participation.status.APPROVED'
        mailed.find { it.language == 'en' }.title == 'en:mail.title:en:participation.status.APPROVED'
        pushed.collect { it.users }.flatten().sort() == ['lea', 'sam']
        pushed.find { it.users == ['lea'] }.title == 'fr:push.title'
        pushed.find { it.users == ['sam'] }.title == 'en:push.title'
    }

    private NotificationService service(List mailed, List pushed) {
        NotificationService service = new NotificationService()
        service.messageSource = new MessageSource() {
            String getMessage(String code, Object[] args, String defaultMessage, Locale locale) {
                defaultMessage
            }
            String getMessage(String code, Object[] args, Locale locale) {
                String text = ([locale.language, code] + (args ?: []).toList()).join(':')
                code == 'mail.body' ? text + ' BODY_STRING' : text
            }
            String getMessage(MessageSourceResolvable resolvable, Locale locale) {
                resolvable.codes ? resolvable.codes[0] : ''
            }
        }
        service.mailerService = [mail: { addresses, title, body, locale = null ->
            mailed << [addresses: addresses, title: title, body: body, language: locale?.language]
        }]
        service.webPushService = [
                absolute   : { String url -> 'http://localhost' + url },
                notifyUsers: { users, title, body, url, urgent = false ->
                    pushed << [users: users*.username, title: title, body: body, url: url, urgent: urgent]
                }
        ]
        service
    }
}
