package flexygames

import grails.gorm.transactions.Transactional
import groovy.time.TimeCategory
import org.apache.shiro.SecurityUtils
import org.apache.shiro.crypto.hash.Sha512Hash
import org.jsoup.Jsoup
import org.jsoup.safety.Safelist
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder

@Transactional
class SessionsService {

	def grailsApplication
	
	MessageSource messageSource
	
	def mailerService
	

	def join(User user, Session session) throws Exception {
		// Check if the session is not in the past
		if (session.date < new Date()) {
			throw new Exception(text('fx.error.tooLateToJoin'))
		}
		// Check if the user is not already a participant
		Participation oldParticipation = Participation.findByPlayerAndSession(user, session)
		if (oldParticipation) {
			throw new Exception(text('fx.error.alreadyParticipant'))
		}
		// Create and save a new participation
		def newParticipation = new Participation(player: user, session:session,
		statusCode: Participation.Status.AVAILABLE.code,
		lastUpdate: new Date(), lastUpdater: user.username)
		if (!newParticipation.save()) {
			throw new Exception("Error on saving : " + newParticipation.errors)
		}
	}

	/**
	 * Creates the shared guest accounts "Invité 1" to "Invité 5" that are missing, at the start of the application.
	 * They are the only guest accounts: bringing a friend never creates one.
	 */
	void ensureGuestPool() {
		Role playerRole = Role.findByName('Player')
		(1..User.GUEST_POOL_SIZE).each { int n ->
			String username = String.format('guest%02d', n) // guest01 to guest05, the names production already uses for the first two
			if (!User.findByUsername(username)) {
				User guest = new User(username: username, firstName: 'Invité ' + n,
						email: username + User.GUEST_EMAIL_DOMAIN,
						passwordHash: new Sha512Hash(UUID.randomUUID().toString()).toHex(), // nobody knows it: no login
						registrationDate: new Date(), guest: true)
				guest.addToRoles(playerRole)
				if (!guest.save()) {
					throw new Exception("Error on saving : " + guest.errors)
				}
			}
		}
	}

	/**
	 * A player of the session (or one of its managers) brings a friend who has no account: he types the friend's first
	 * name, and the friend gets one of the guest accounts not yet in the session (never shown). With every guest account
	 * already in, the session takes no more guests. The guest joins the session as available, like any player who signs up.
	 */
	Participation addGuest(User inviter, Session session, String rawName) throws Exception {
		if (session.date < new Date() || session.canceled) {
			throw new Exception(text('fx.error.tooLateToJoin'))
		}
		if (!Participation.findByPlayerAndSession(inviter, session) && !session.isManagedBy(inviter.username)) {
			throw new Exception(text('fx.guest.error.notParticipant'))
		}
		// The first name. It is shown in many places, some without HTML encoding: letters, digits, spaces, dots and hyphens only
		String name = (rawName ?: '').replaceAll(/\s+/, ' ').trim()
		if (!name) {
			throw new Exception(text('fx.guest.error.nameRequired'))
		}
		if (name.length() > Participation.GUEST_NAME_MAX_SIZE || !(name ==~ /[\p{L}\p{N} .\-]+/)) {
			throw new Exception(text('fx.guest.error.name', Participation.GUEST_NAME_MAX_SIZE))
		}
		def playerIds = session.participations*.player*.id
		User guest = User.listGuests().find { !(it.id in playerIds) }
		if (!guest) {
			throw new Exception(text('fx.guest.full', User.GUEST_POOL_SIZE))
		}
		def participation = new Participation(player: guest, session: session, invitedBy: inviter, guestName: name,
				statusCode: Participation.Status.AVAILABLE.code,
				lastUpdate: new Date(), lastUpdater: inviter.username)
		session.addToParticipations(participation)
		if (!participation.save()) {
			throw new Exception("Error on saving : " + participation.errors)
		}
		return participation
	}

	/** The player who brought the guest, or a manager, takes him out of a session to come. The guest account stays. */
	void removeGuest(User remover, Participation participation) throws Exception {
		User guest = participation.player
		Session session = participation.session
		if (!guest.guest) {
			throw new Exception(text('fx.guest.error.notGuest'))
		}
		if (participation.invitedBy?.id != remover.id && !session.isManagedBy(remover.username)) {
			throw new Exception(text('fx.guest.error.notAllowed'))
		}
		if (session.date < new Date()) {
			throw new Exception(text('fx.guest.error.past'))
		}
		session.removeFromParticipations(participation)
		guest.removeFromParticipations(participation)
		participation.delete(flush: true)
	}

	def updatePlayerStatus(User updater, Participation participation, String newStatus, String userLogText) throws Exception  {

		///////////////////////////////////////////////////////////////////////////////////////////
		// Authorization
		///////////////////////////////////////////////////////////////////////////////////////////

		// Checking if user is not admin or manager
		if (!SecurityUtils.getSubject().hasRole("Administrator")
		&& !participation.session.isManagedBy(updater.username)) {
			// Standard users can use 3 status only
			if (newStatus != Participation.Status.REQUESTED.code &&
			newStatus != Participation.Status.AVAILABLE.code  &&
			newStatus != Participation.Status.DECLINED.code) {
				throw new Exception(text('fx.error.managerStatusOnly'))
			}
			// Check if the session is not in the past
			if (participation.session.date < new Date()) {
				throw new Exception(text('fx.error.tooLateToJoin'))
			}
			// Check that session isn't entered into locking mode if the new status is DECLINED
			if (newStatus == Participation.Status.DECLINED.code && participation.session.lockingDate < new Date()) {
				throw new Exception(text('fx.error.statusLocked', participation.session.lockingDate))
			}
			// Check user is changing his own status
			if (updater != participation.player) {
				throw new Exception(text('fx.error.othersStatus'))
			}
		}

		// Checking if user is admin or manager
		else {
			// if new status is a reporting status, check session has begun
			if (participation.session.date > new Date() &&
			(newStatus == Participation.Status.DONE_GOOD.code ||
			newStatus == Participation.Status.DONE_LATE.code  ||
			newStatus == Participation.Status.DONE_BAD.code  ||
			newStatus == Participation.Status.UNDONE.code )) {
				throw new Exception(text('fx.error.reportBeforeStart'))
			}
		}

		///////////////////////////////////////////////////////////////////////////////////////////
		// Status update
		///////////////////////////////////////////////////////////////////////////////////////////

		String oldStatusCode = participation.statusCode
		participation.setStatusCode(newStatus)
		participation.setLastUpdate(new Date())
		participation.setLastUpdater(updater.username)
		// Truncate and clean the user log text before insert it into DB
		String userLog = userLogText
		if (!userLog || userLog == 'null') {
			userLog = ''
		}
		userLog = Jsoup.clean(userLog, Safelist.relaxed()) // damned <img> tags are not cleaned !
		userLog = userLog.substring(0, (userLog.length() > Participation.USER_LOG_MAX_SIZE ? Participation.USER_LOG_MAX_SIZE : userLog.length()))
		participation.setUserLog(userLog)
		if (participation.save()) {
			//flash.message = "Participation status for <b>$participation.player</b> has been successfuly updated !"
		} else {
			throw new Exception("Error on saving : " + participation.errors)
		}

		///////////////////////////////////////////////////////////////////////////////////////////
		// If player is approved, check he was not available on other sessions at the same time
		///////////////////////////////////////////////////////////////////////////////////////////

		if (newStatus == Participation.Status.APPROVED.code || newStatus == Participation.Status.APPROVED_EXTRA.code) {

			// Compute date range for sessions in conflit
			def minDate = participation.session.date
			def maxDate = participation.session.date
			use(TimeCategory) {
				minDate -= 60.minutes
				maxDate += 60.minutes
			}

			// Find other participations of the player where he is available or in waiting list
			def otherParticipations = Participation.findAll("""from Participation where 
			id != :id and 
			player = :player and 
			(statusCode = 'AVAILABLE' or statusCode = 'WAITING_LIST') and
			session.date >= :minDate and
			session.date <= :maxDate """,
					[id: participation.id, player: participation.player, minDate: minDate, maxDate: maxDate])

			// Update them to declined
			otherParticipations.each { p ->
				// Stats matter
				if (p.statusCode == Participation.Status.WAITING_LIST.code) {
					p.player.waitingListLastDate = null
					p.player.waitingListCounter -= 1
				}
				p.statusCode = Participation.Status.DECLINED
				p.userLog = "Status has been automatically set to declined because the player has been approved on " +
						"<a href=\"" + grailsApplication.config.grails.serverURL + '/sessions/show/' +
						participation.session.id + "\">another session</a> at the same time"
			}
		}

		///////////////////////////////////////////////////////////////////////////////////////////
		// Email notification
		///////////////////////////////////////////////////////////////////////////////////////////

		// TODO get Locale from user profile
		def locale = new Locale("en","Us")

		// If the status update has not been performed by user itself, notify him by email
		if (updater != participation.player) {
			def title = messageSource.getMessage('mail.statusUpdateNotification.title', [
				messageSource.getMessage("participation.status." + participation.statusCode, [].toArray(), locale), 
				participation.session
			].toArray(), locale)
			def body = messageSource.getMessage('mail.statusUpdateNotification.body', [
				updater.username,
				'' + grailsApplication.config.grails.serverURL + '/sessions/show/' + participation.session.id,
				participation.session,
				messageSource.getMessage("participation.status." + participation.statusCode, [].toArray(), locale),
				participation.session.group.defaultTeams.first()
			].toArray(), locale)
			body = body.replace("USER_LOG", participation.userLog)
			mailerService.mail(participation.player.email, title, body)
		}

		// If a non manager user change its status from APPROVED to DECLINED, notify managers by email
		if ((oldStatusCode == Participation.Status.APPROVED.code || oldStatusCode == Participation.Status.APPROVED_EXTRA.code)
			&& newStatus == Participation.Status.DECLINED.code && !participation.session.isManagedBy(updater.username)) {
			def title = messageSource.getMessage('mail.statusUpdateNotificationForManager.title', 
				[updater.username, participation.session].toArray(), locale)
			def body = messageSource.getMessage('mail.statusUpdateNotificationForManager.body', [
				updater.username,
				'' + grailsApplication.config.grails.serverURL + '/sessions/show/' + participation.session.id,
				participation.session,
				messageSource.getMessage("participation.status." + participation.statusCode, [].toArray(), locale)
			].toArray(), locale)
			body = body.replace("USER_LOG", participation.userLog)
			participation.session.managers.each{manager ->
				mailerService.mail(manager.email, title, body)
			}
		}

		///////////////////////////////////////////////////////////////////////////////////////////
		// Statistics update
		///////////////////////////////////////////////////////////////////////////////////////////

		User updatedUser = participation.player
		def oldParticipation = new Participation(statusCode: oldStatusCode)

		// If previous status was effective but new status is not, decrement player part counter
		if (oldParticipation.isEffective() && !participation.isEffective()) {
			updatedUser.participationCounter -= 1
		}
		// If new status is effective but old status was not, increment player part counter
		if (!oldParticipation.isEffective() && participation.isEffective()) {
			updatedUser.participationCounter += 1
		}

		// Update status counter with its last date
		if (newStatus == Participation.Status.UNDONE.code) {
			updatedUser.absenceLastDate = participation.session.date
			updatedUser.absenceCounter += 1
		}
		if (newStatus == Participation.Status.DONE_LATE.code) {
			updatedUser.delayLastDate = participation.session.date
			updatedUser.delayCounter += 1
		}
		if (newStatus == Participation.Status.DONE_BAD.code) {
			updatedUser.gateCrashLastDate = participation.session.date
			updatedUser.gateCrashCounter += 1
		}
		if (newStatus == Participation.Status.WAITING_LIST.code) {
			updatedUser.waitingListLastDate = participation.session.date
			updatedUser.waitingListCounter += 1
		}
		if (oldStatusCode == Participation.Status.UNDONE.code) {
			updatedUser.absenceLastDate = null
			updatedUser.absenceCounter -= 1
		}
		if (oldStatusCode == Participation.Status.DONE_LATE.code) {
			updatedUser.delayLastDate = null
			updatedUser.delayCounter -= 1
		}
		if (oldStatusCode == Participation.Status.DONE_BAD.code) {
			updatedUser.gateCrashLastDate = null
			updatedUser.gateCrashCounter -= 1
		}
		if (oldStatusCode == Participation.Status.WAITING_LIST.code) {
			updatedUser.waitingListLastDate = null
			updatedUser.waitingListCounter -= 1
		}

		if (!updatedUser) {
			throw new Exception("Error on updating user : " + participation.player.errors)
		}

		// A player who is no longer accepted for a pitch leaves its compositions (Forfait, waiting list, other pitch...)
		participation.session.compositions?.each { Composition composition ->
			if (!(newStatus in Composition.eligibleStatusesFor(composition.field))) {
				CompositionItem item = composition.items?.find { it.player == updatedUser }
				if (item) {
					composition.removeFromItems(item)
					item.delete()
				}
			}
		}

				log.debug "Ok participation and user has been updated after a status change"
	}

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
