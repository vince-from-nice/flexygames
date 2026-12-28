package flexygames

import org.springframework.context.MessageSource

/**
 * Sends one site event by email and by Web Push. Each player keeps the channels he left on.
 * Title and body are message codes, filled in each recipient's language.
 * bodyForMail replaces the body in the email when the mail needs a longer text (a reminder, a comment).
 * The same absolute URL is added at the end of the mail and sent with the push.
 * Contact messages and password resets are not events: they call MailerService directly.
 */
class NotificationService {

    def grailsApplication
    def mailerService
    def webPushService

    MessageSource messageSource

    /**
     * @param event users, url, title, titleArgs, body, bodyArgs, bodyForMail, bodyForMailArgs, urgent, mailOnlyWithoutPush
     *              An argument value [message: 'some.code'] is translated in the recipient's language.
     *              With mailOnlyWithoutPush, a player reached by push is not mailed.
     * @return how many players are mailed
     */
    int notify(Map event) {
        Collection users = event.users ?: []
        Collection mailed = users.findAll { it?.email && it.notifyByEmail != false }
        Collection pushed = users.findAll { it && it.notifyByPush != false }
        if (event.mailOnlyWithoutPush) {
            Set<Long> subscribed = webPushService.subscribedIds(pushed)
            pushed = pushed.findAll { it.id in subscribed }
            mailed = mailed - pushed
        }
        String url = absolute(event.url as String)
        boolean urgent = event.urgent ? true : false
        mailed.groupBy { localeOf(it) }.each { Locale locale, Collection group ->
            String title = text(event.title as String, event.titleArgs as Map, locale)
            String body = text((event.bodyForMail ?: event.body) as String, (event.bodyForMail ? event.bodyForMailArgs : event.bodyArgs) as Map, locale)
            body = body + '<br><br>' + text('mail.detailsLink', [url: url], locale)
            mailerService.mail(group*.email, title, body, locale)
        }
        pushed.groupBy { localeOf(it) }.each { Locale locale, Collection group ->
            String title = text(event.title as String, event.titleArgs as Map, locale)
            String body = text(event.body as String, event.bodyArgs as Map, locale)
            webPushService.notifyUsers(group, title, body, url, urgent)
        }
        mailed.size()
    }

    String absolute(String url) {
        if (!url) return '/'
        if (url.startsWith('http://') || url.startsWith('https://')) return url
        String path = url.startsWith('/') ? url : '/' + url
        def configured = grailsApplication?.config?.grails?.serverURL
        String base = configured instanceof CharSequence ? configured.toString().trim() : ''
        if (!base || base == 'null') return path
        (base.endsWith('/') ? base.substring(0, base.length() - 1) : base) + path
    }

    private static Locale localeOf(User user) {
        user?.language == 'en' ? Locale.ENGLISH : Locale.FRENCH
    }

    private String text(String code, Map args, Locale locale) {
        if (!code) return ''
        String pattern = messageSource.getMessage(code, null, code, locale)
        if (!args) return pattern
        String result = pattern
        args.keySet().sort { -it.toString().length() }.each { key ->
            def value = args[key]
            String replacement = value instanceof Map && value.message
                    ? messageSource.getMessage(value.message as String, null, value.message as String, locale)
                    : (value == null ? '' : value.toString())
            result = result.replace('{' + key + '}', replacement)
        }
        result
    }
}
