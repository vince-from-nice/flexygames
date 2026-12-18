package flexygames

/**
 * Sends one site event by email and by Web Push. Each player keeps the channels he left on.
 * Contact messages and password resets are not events: they call MailerService directly.
 */
class NotificationService {

    def mailerService
    def webPushService

    /**
     * @param pushUsers receivers of the push when they differ from the mail (a comment mails its author and pushes the other watchers)
     * @return how many players are mailed
     */
    int notify(Collection users, String mailTitle, String mailBody, String pushTitle, String pushBody, String url,
               boolean urgent = false, Collection pushUsers = null) {
        Collection mailed = (users ?: []).findAll { it?.email && it.notifyByEmail != false }
        Collection pushed = (pushUsers == null ? users : pushUsers).findAll { it && it.notifyByPush != false }
        if (mailed) {
            mailerService.mail(mailed*.email, mailTitle, mailBody)
        }
        if (pushed) {
            webPushService.notifyUsers(pushed, pushTitle, pushBody, webPushService.absolute(url), urgent)
        }
        mailed.size()
    }
}
