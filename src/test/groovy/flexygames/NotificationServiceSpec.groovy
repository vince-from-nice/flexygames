package flexygames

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
        int count = service.notify([emailOnly, pushOnly, both, neither], 'Mail', '<p>Body</p>', 'Push', 'Short', '/sessions/show/4', true)

        then:
        count == 2
        mailed == [['mail@flexygames.test', 'both@flexygames.test']]
        pushed == [[['push', 'both'], 'http://localhost/sessions/show/4', true]]
    }

    void "a comment mails its author and pushes the other watchers"() {
        given:
        def mailed = []
        def pushed = []
        NotificationService service = service(mailed, pushed)
        User author = new User(username: 'author', email: 'author@flexygames.test')
        User watcher = new User(username: 'watcher', email: 'watcher@flexygames.test', notifyByEmail: false)

        when:
        int count = service.notify([author, watcher], 'Mail', 'Body', 'Push', 'Short', '/sessions/show/4', false, [watcher])

        then:
        count == 1
        mailed == [['author@flexygames.test']]
        pushed == [[['watcher'], 'http://localhost/sessions/show/4', false]]
    }

    private NotificationService service(List mailed, List pushed) {
        NotificationService service = new NotificationService()
        service.mailerService = [mail: { addresses, title, body -> mailed << addresses }]
        service.webPushService = [
                absolute    : { String url -> 'http://localhost' + url },
                notifyUsers : { users, title, body, url, urgent = false -> pushed << [users*.username, url, urgent] }
        ]
        service
    }
}
