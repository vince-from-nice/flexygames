package flexygames

import grails.gorm.transactions.Transactional
import groovy.time.TimeCategory
import org.apache.shiro.SecurityUtils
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

	/** A player of the session, or a manager, brings a guest without an account, until the session starts. */
	SessionGuest addGuest(User user, Session session, String name) throws Exception {
		if (session.date < new Date()) {
			throw new Exception(text('fx.error.tooLateForGuest'))
		}
		if (!session.isManagedBy(user.username)) {
			Participation participation = Participation.findByPlayerAndSession(user, session)
			if (!participation || participation.statusCode in [Participation.Status.DECLINED.code, Participation.Status.REMOVED.code]) {
				throw new Exception(text('fx.error.guestNotParticipant'))
			}
		}
		def guest = new SessionGuest(name: name?.trim(), session: session, invitedBy: user, creation: new Date())
		if (!guest.validate()) {
			throw new Exception(text('fx.error.guestName', SessionGuest.NAME_MAX_SIZE))
		}
		session.addToGuests(guest)
		guest.save(failOnError: true)
	}

	/** The player who brought the guest, or a manager, takes the guest off the session. */
	void removeGuest(User user, SessionGuest guest) throws Exception {
		if (!guest.isRemovableBy(user)) {
			throw new Exception(text('fx.error.othersGuest'))
		}
		if (guest.session.date < new Date() && !guest.session.isManagedBy(user.username)) {
			throw new Exception(text('fx.error.tooLateForGuest'))
		}
		guest.session.removeFromGuests(guest)
		guest.delete()
	}

	/** Only a manager gives a guest a status, as for the players. */
	void updateGuestStatus(User user, SessionGuest guest, String statusCode) throws Exception {
		if (!guest.session.isManagedBy(user.username)) {
			throw new Exception(text('fx.error.managerStatusOnly'))
		}
		if (!(statusCode in SessionGuest.STATUSES)) {
			throw new Exception(text('fx.error.guestStatus'))
		}
		guest.statusCode = statusCode
		guest.save(failOnError: true)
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
