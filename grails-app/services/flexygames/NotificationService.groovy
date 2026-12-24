package flexygames

import org.springframework.context.MessageSource

/**
 * Sends one site event by email and by Web Push. Each player keeps the channels he left on.
 * Titles and bodies are message codes: each recipient gets them in his own language.
 * Contact messages and password resets are not events: they call MailerService directly.
 */
class NotificationService {

    def mailerService
    def webPushService

    MessageSource messageSource

    /**
     * Event keys:
     * users, pushUsers (optional, when push receivers differ from mail),
     * url, urgent,
     * mailTitle / mailTitleArgs, or mailTitleText for a free title,
     * mailBody / mailBodyArgs, mailReplace for tokens such as USER_LOG,
     * pushTitle / pushTitleArgs, or pushTitleText,
     * pushBody / pushBodyArgs, or pushBodyText for a free body.
     *
     * An argument can be a nested code: [message: 'participation.status.APPROVED'].
     *
     * @return how many players are mailed
     */
    int notify(Map event) {
        Collection users = event.users ?: []
        Collection pushUsers = event.containsKey('pushUsers') ? (event.pushUsers ?: []) : users
        Collection mailed = users.findAll { it?.email && it.notifyByEmail != false }
        Collection pushed = pushUsers.findAll { it && it.notifyByPush != false }
        mailed.groupBy { localeOf(it) }.each { Locale locale, Collection group ->
            String title = event.mailTitleText ?: render(event.mailTitle, event.mailTitleArgs, locale)
            String body = render(event.mailBody, event.mailBodyArgs, locale)
            body = replaceTokens(body, event.mailReplace)
            mailerService.mail(group*.email, title, body, locale)
        }
        pushed.groupBy { localeOf(it) }.each { Locale locale, Collection group ->
            String title = event.pushTitleText ?: render(event.pushTitle, event.pushTitleArgs, locale)
            String body = event.containsKey('pushBodyText') ? (event.pushBodyText ?: '') : render(event.pushBody, event.pushBodyArgs, locale)
            webPushService.notifyUsers(group, title, body, webPushService.absolute(event.url), event.urgent ? true : false)
        }
        mailed.size()
    }

    private static Locale localeOf(User user) {
        user?.language == 'en' ? Locale.ENGLISH : Locale.FRENCH
    }

    private String render(Object code, Object args, Locale locale) {
        if (!code) return ''
        messageSource.getMessage(code as String, resolveArgs(args, locale), locale)
    }

    private Object[] resolveArgs(Object args, Locale locale) {
        List list = args instanceof Collection ? args as List : (args == null ? [] : [args])
        list.collect { arg ->
            if (arg instanceof Map && arg.message) {
                messageSource.getMessage(arg.message as String, resolveArgs(arg.args, locale), locale)
            } else {
                arg
            }
        } as Object[]
    }

    private static String replaceTokens(String body, Object replacements) {
        if (!body || !(replacements instanceof Map)) return body
        String result = body
        replacements.each { key, value ->
            result = result.replace(key as String, value == null ? '' : value.toString())
        }
        result
    }
}
