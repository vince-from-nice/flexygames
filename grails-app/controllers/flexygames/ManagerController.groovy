package flexygames

import grails.gorm.transactions.Transactional
import groovy.json.JsonSlurper;

import java.text.SimpleDateFormat

import org.jsoup.Jsoup
import org.jsoup.safety.Safelist
import org.springframework.dao.DataIntegrityViolationException

@Transactional
class ManagerController {

	def mailerService

	def notificationService

	def sessionsService

	/*********************************************************************************************
	 * Session basic management
	 *********************************************************************************************/

	def createSession = {
		SessionGroup groupInstance = SessionGroup.get(params.id)
		if (!groupInstance) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'sessionGroup.label', default: 'SessionGroup'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!groupInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfGroup')
			return redirect(controller: "sessions", action: "list")
		}
		Session sessionInstance = new Session()
		sessionInstance.setGroup(groupInstance)
		sessionInstance.setDate(new Date() + 2)
		sessionInstance.setRdvBeforeStart(groupInstance.social ? 0 : 10)
		sessionInstance.setDuration(groupInstance.getDefaultDuration())
		sessionInstance.setLockingTime(groupInstance.defaultLockingTime)
		sessionInstance.setType(groupInstance.getDefaultType())
		sessionInstance.setPlayground(groupInstance.getDefaultPlayground())
		render(view: "sessionForm", model: [sessionInstance: sessionInstance])
	}

	def createSocialSession = {
		Team team = Team.get(params.id)
		if (!team) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'team.label', default: 'Team'), params.id])}"
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		if (!team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller: "teams", action: "show", id: team.id)
		}
		SessionGroup groupInstance = team.socialSessionGroups ? team.socialSessionGroups.first() : null
		Session sessionInstance = new Session()
		sessionInstance.setGroup(groupInstance)
		sessionInstance.setDate(new Date() + 2)
		sessionInstance.setRdvBeforeStart(0)
		sessionInstance.setDuration(groupInstance?.defaultDuration ?: 120)
		sessionInstance.setLockingTime(groupInstance?.defaultLockingTime ?: 0)
		sessionInstance.setType(groupInstance?.defaultType ?: defaultTypeFor(team))
		sessionInstance.setPlayground(groupInstance?.defaultPlayground)
		render(view: "sessionForm", model: [sessionInstance: sessionInstance, socialTeam: team])
	}

	private GameType defaultTypeFor(Team team) {
		team.sessionGroups.find { it.defaultType }?.defaultType ?: GameType.list(max: 1)[0]
	}

	private SessionGroup findOrCreateSocialGroup(Team team) {
		if (team.socialSessionGroups) {
			return team.socialSessionGroups.first()
		}
		SessionGroup group = new SessionGroup(
				name: "Événements sociaux pour ${team.name}",
				competition: false,
				social: true,
				visible: true,
				defaultTeams: [] as TreeSet,
				defaultType: defaultTypeFor(team),
				defaultPlayground: null,
				defaultMinPlayerNbr: 1,
				defaultMaxPlayerNbr: 50,
				defaultPreferredPlayerNbr: 10,
				defaultDuration: 120,
				defaultLockingTime: 0,
				ballsTaskNeeded: false,
				jerseyTaskNeeded: false
		)
		team.addToSessionGroups(group)
		group.save(flush: true, failOnError: true)
		team.save(flush: true, failOnError: true)
		return group
	}

	def addSession = {
		def user = request.currentUser
		Team socialTeam = params.socialTeamId ? Team.get(params.socialTeamId) : null
		SessionGroup groupInstance
		if (socialTeam) {
			if (!socialTeam.isManagedBy(user.username)) {
				flash.error = message(code: 'fx.flash.notManagerOfTeam')
				return redirect(controller: "teams", action: "show", id: socialTeam.id)
			}
			groupInstance = findOrCreateSocialGroup(socialTeam)
		} else {
			groupInstance = SessionGroup.get(params.group?.id)
			if (!groupInstance) {
				flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'sessionGroup.label', default: 'SessionGroup'), params.id])}"
				return redirect(controller: "sessions", action: "list")
			}
			if (!groupInstance.isManagedBy(user.username)) {
				flash.error = message(code: 'fx.flash.notManagerOfGroup')
				return redirect(controller: "sessions", action: "list")
			}
		}
		def sessionInstance = new Session(params)
		sessionInstance.group = groupInstance
		if (!sessionInstance.type) {
			sessionInstance.type = groupInstance.defaultType
		}
		if (groupInstance.social && !params['playground.id'] && !params.playground?.id) {
			sessionInstance.playground = null
		}
		if (!groupInstance.social) {
			sessionInstance.customLocation = null
		}
		sessionInstance.setCreator(user);
		sessionInstance.setCreation(new Date())
		if (sessionInstance.save()) {
			// By default add 2 reminders at -24h and -72h
			def reminder1 = new Reminder(minutesBeforeSession: 60 * 24, session: sessionInstance)
			def reminder2 = new Reminder(minutesBeforeSession: 60 * 72, session: sessionInstance)
			if (reminder1.save() && reminder2.save() ) {
				flash.message = message(code: 'fx.flash.sessionCreated', args: [sessionInstance.id.toString()])
			} else {
				flash.message = message(code: 'fx.flash.sessionCreatedNoReminders', args: [sessionInstance.id.toString()])
			}
			// Need to add new task ?
			if (params.taskTypeId && params.taskUserId) {
				TaskType taskType = TaskType.get(params.taskTypeId)
				User taskUser = User.get(params.taskUserId)
				Task task = new Task(user: taskUser, session: sessionInstance, type: taskType)
				sessionInstance.addToTasks(task)
			}
			redirect(controller:"sessions", action: "show", id: sessionInstance.id)
		}
		else {
			render(view: "sessionForm", model: [sessionInstance: sessionInstance, socialTeam: socialTeam])
		}
	}

	def editSession = {
		def sessionInstance = Session.get(params.id)
		if (!sessionInstance) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!sessionInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: sessionInstance.id])
		}
		render(view: "sessionForm", model: [sessionInstance: sessionInstance])
	}

	def updateSession = {
		def sessionInstance = Session.get(params.id)
		if (!sessionInstance) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!sessionInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: sessionInstance.id])
		}
		if (params.version) {
			def version = params.version.toLong()
			if (sessionInstance.version > version) {

				sessionInstance.errors.rejectValue("version", "default.optimistic.locking.failure", [
					message(code: 'session.label', default: 'Session')]
				as Object[], "Another user has updated this Session while you were editing")
				render(view: "sessionForm", model: [sessionInstance: sessionInstance])
				return
			}
		}
		sessionInstance.properties = params
		if (sessionInstance.group?.social && !params['playground.id'] && !params.playground?.id) {
			sessionInstance.playground = null
		}
		if (!sessionInstance.group?.social) {
			sessionInstance.customLocation = null
		}
		// Need to add new task ?
		if (params.taskTypeId && params.taskUserId) {
			TaskType taskType = TaskType.get(params.taskTypeId)
			User taskUser = User.get(params.taskUserId)
			Task task = new Task(user: taskUser, session: sessionInstance, type: taskType)
			sessionInstance.addToTasks(task)
		}
		// Need to add new reminder ?
		if (params.minutesForNewReminder) {
			def reminder = new Reminder(minutesBeforeSession: 60 * Integer.parseInt(params.minutesForNewReminder), session: sessionInstance)
			sessionInstance.reminders.add(reminder)
		}
		sessionInstance.lastUpdate = new Date()
		sessionInstance.lastUpdater = user
		if (!sessionInstance.hasErrors() && sessionInstance.save()) {
			flash.message = "${message(code: 'default.updated.message', args: [message(code: 'session.label', default: 'Session'), sessionInstance.id])}"
			redirect(controller:"sessions", action: "show", id: sessionInstance.id)
		}
		else {
			render(view: "sessionForm", model: [sessionInstance: sessionInstance])
		}
	}
	
	def deleteReminder = {
		def reminder = Reminder.get(params.id)
		if (!reminder) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'reminder.label', default: 'Reminder'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def sessionInstance = reminder.session
		def user = request.currentUser
		if (!sessionInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: sessionInstance.id])
		}
		reminder.delete()
		flash.message = message(code: 'fx.flash.reminderDeleted')
		render(view: "sessionForm", model: [sessionInstance: sessionInstance])
	}

	def deleteTask = {
		def task = Task.get(params.id)
		if (!task) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'task.label', default: 'Task'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def sessionInstance = task.session
		def user = request.currentUser
		if (!sessionInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: sessionInstance.id])
		}
		task.delete()
		flash.message = message(code: 'fx.flash.taskDeleted')
		render(view: "sessionForm", model: [sessionInstance: sessionInstance])
	}

	def duplicateSession = {
		Session oldSession = Session.get(params.id)
		if (!oldSession) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!oldSession.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: oldSession.id])
		}
		def duplicationOffset = Integer.parseInt(params.duplicationOffset)
		if (Session.findByGroupAndDate(oldSession.group, oldSession.date + duplicationOffset)) {
			flash.error = message(code: 'fx.flash.duplicateExists', args: [duplicationOffset])
			return redirect(controller:"sessions", action: "show", id: oldSession.id)
		}
		Session newSession = new Session(group: oldSession.group, type: oldSession.type, playground: oldSession.playground,
				customLocation: oldSession.customLocation,
				date: oldSession.date + duplicationOffset, duration: oldSession.duration,
				rdvBeforeStart: oldSession.rdvBeforeStart, lockingTime: oldSession.lockingTime,
				creation: new Date(), creator: user)
		if (!newSession.hasErrors() && newSession.save()) {
			flash.message = "${message(code: 'default.created.message', args: [message(code: 'session.label', default: 'Session'), newSession.id])}"
			// duplicate related reminders too
			oldSession.reminders.each { currentReminder ->
				def newReminder = new Reminder(session: newSession, minutesBeforeSession: currentReminder.minutesBeforeSession, jobExecuted: false)
				if (newReminder.hasErrors() || !newReminder.save()) {
					flash.message << "<br/>Sorry, an error has occured on duplicating $currentReminder (details: $newReminder.errors)"
				}
			}
			redirect(controller:"sessions", action: "show", id: newSession.id)
		} else {
			flash.error = message(code: 'fx.flash.duplicateError', args: [oldSession, newSession.errors])
			redirect(controller:"sessions", action: "show", id: oldSession.id)
		}
	}

	def cancelSession = {
		def sessionInstance = Session.get(params.id)
		if (!sessionInstance) {
			flash.error = message(code: 'default.not.found.message', args: [
					message(code: 'session.label', default: 'Session'),
					params.id
			])
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!sessionInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: sessionInstance.id])
		}
		sessionInstance.canceled = true
		sessionInstance.cancelationDate = new Date()
		sessionInstance.cancelationLog = params.cancelationLog
		sessionInstance.cancelationUser = user
		def players = []
		sessionInstance.participations.each { p ->
			// Notify every non declined participant
			if (p.statusCode != Participation.Status.DECLINED) {
				players << p.player
			}
		}
		def title = message(code: 'mail.cancelSession.title')
		def body = message(code: 'mail.cancelSession.body', args: ['' + grailsApplication.config.grails.serverURL + '/sessions/show/' + sessionInstance.id,
																   sessionInstance, sessionInstance.cancelationUser,
																   sessionInstance.cancelationDate, sessionInstance.cancelationLog])
		notificationService.notify(players, title, body,
				message(code: 'push.cancel.title'),
				sessionInstance.cancelationLog ?: sessionInstance.toString(),
				'/sessions/show/' + sessionInstance.id, true)
		flash.message = message(code: 'management.session.cancelSuccess')
		redirect(controller:"sessions", action: "show", id: sessionInstance.id)
	}

	def deleteSession = {
		def sessionInstance = Session.get(params.id)
		if (!sessionInstance) {
			flash.error = message(code: 'default.not.found.message', args: [
				message(code: 'session.label', default: 'Session'),
				params.id
			])
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!sessionInstance.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: sessionInstance.id])
		}
		// Decrement participation and posts counters for participants
		for (User player : sessionInstance.getEffectiveParticipants()) {
			player.participationCounter -= 1
		}
		for (User player : sessionInstance.getParticipantsByStatus(Participation.Status.UNDONE.code)) {
			player.absenceCounter -= 1
		}
		for (User player : sessionInstance.getParticipantsByStatus(Participation.Status.DONE_LATE.code)) {
			player.delayCounter -= 1
		}
		for (User player : sessionInstance.getParticipantsByStatus(Participation.Status.DONE_BAD.code)) {
			player.gateCrashCounter -= 1
		}
		for (User player : sessionInstance.getParticipantsByStatus(Participation.Status.WAITING_LIST.code)) {
			player.waitingListCounter -= 1
		}
		for (SessionComment comment : sessionInstance.comments) {
			comment.user.commentCounter -= 1
		}
		try {
			sessionInstance.delete()
			flash.message = message(code: 'default.deleted.message', args: [
				message(code: 'session.label', default: 'Session'),
				params.id
			])
			return redirect(controller: "teams", action: "show", id: sessionInstance.group.defaultTeams[0].id)
		} catch (DataIntegrityViolationException e) {
			flash.error = message(code: 'default.not.deleted.message', args: [
				message(code: 'session.label', default: 'Session'),
				params.id
			])
			redirect(controller:"sessions", action: "show", id: sessionInstance.id)
		}
	}

	/*********************************************************************************************
	 * Session participations management
	 *********************************************************************************************/

	def requestExtraPlayer = {
		def s = Session.get(params.id)
		if (!s) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!s.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		def newPlayer = (params.internalUserId.length() > 0 ? User.get(params.internalUserId) : User.get(params.externalUserId))
		if (!newPlayer) {
			flash.error = message(code: 'fx.flash.userNotFound', args: [params.id])
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		def oldParticipation = Participation.findByPlayerAndSession(newPlayer, s)
		if (oldParticipation) {
			flash.error = "$newPlayer is already a participant of the session !"
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		def newParticipation = new Participation(player: newPlayer, session:s,
		statusCode: Participation.Status.REQUESTED.code,
		//activityLog: new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date()) + " : participation is " + Participation.Status.REQUESTED.code
		lastUpdate: new Date(), lastUpdater: user.username)
		if (newParticipation.save()) flash.message = message(code: 'fx.flash.participantAdded', args: [newPlayer, s])
		else flash.error = message(code: 'fx.flash.participationError', args: [newPlayer, newParticipation.errors])
		redirect(controller: "sessions", action: "show", id: params.id)
	}

	def requestAllRegulars = { return requestMissingPlayers(true) }

	def requestAllTourists = {
		//return requestMissingPlayers(false)
		flash.error = message(code: 'fx.flash.mailDisabled')
		redirect(controller: "sessions", action: "show", id: params.id)
	}

	def requestMissingPlayers = { boolean regular ->
		def s = Session.get(params.id)
		if (!s) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!s.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		def teams = s.group.defaultTeams
		def newPlayers = []
		// create a new participation for users of the group's default teams if it's needed
		teams.each{ team ->
			team.memberships.each { ms ->
				def alreadyExists = false
				s.participations.each { participation ->
					if (participation.player == ms.user) {
						alreadyExists = true
					}
				}
				if (!alreadyExists) {
					// checked user membership for the team
					if ((!s.group.competition && (regular ? ms.regularForTraining : !ms.regularForTraining))
					|| (s.group.competition && (regular ? ms.regularForCompetition : !ms.regularForCompetition))) {
						def newParticipation = new Participation(player: ms.user, session: s,
						statusCode: Participation.Status.REQUESTED.code,
						lastUpdate: new Date(), lastUpdater: user.username)
						newParticipation.save()
						newPlayers << ms.user
					}
				}
			}
		}
		flash.message = message(code: 'fx.flash.participationsCreated', args: [teams, newPlayers])
		redirect(controller: "sessions", action: "show", id: params.id)
	}

	def updateParticipationStatus = {
		def session = Session.get(params.id)
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		try {
			boolean atLeastOnePlayerUpdated = false
			params.keySet().each { param ->
				if (param.startsWith('selectParticipation')) {
					def participationId = param.substring('selectParticipation'.length())
					Participation participation = Participation.get(participationId)
					sessionsService.updatePlayerStatus(user, participation, params.statusCode, params.userLog)
					atLeastOnePlayerUpdated = true
				}
			}
			def newStatus = message(code: 'participation.status.' + params.statusCode)
			if (atLeastOnePlayerUpdated) {
				flash.message = "${message(code: 'management.participations.statusUpdateOk', args: [newStatus])}"
			} else {
				flash.error = "${message(code: 'management.participations.statusUpdateEmpty')}"
			}
		} catch (Exception e) {
			log.error "Exception on status update: ${e.message}", e
			flash.error = "${message(code: 'session.show.update.error', args: [e.message])}"
			return redirect(controller: "sessions", action: "show", id:session.id)
		}
		redirect(controller: "sessions", action: "show", id: params.id)
	}

	def approveAvailableParticipants = {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		try {
			boolean atLeastOnePlayerUpdated = false
			session.participations.each{ participation ->
				if (participation.statusCode == Participation.Status.AVAILABLE.code) {
					sessionsService.updatePlayerStatus(user, participation, Participation.Status.APPROVED.code, params.userLog)
					atLeastOnePlayerUpdated = true
				}
			}
			def newStatus = message(code: 'participation.status.' + Participation.Status.APPROVED.code)
			if (atLeastOnePlayerUpdated) {
				flash.message = "${message(code: 'management.participations.statusUpdateOk', args: [newStatus])}"
			} else {
				flash.error = message(code: 'fx.flash.noAvailablePlayers')
			}
		} catch (Exception e) {
			log.error "Exception on status update: ${e.message}", e
			flash.error = "${message(code: 'session.show.update.error', args: [e.message])}"
			return redirect(controller: "sessions", action: "show", id:session.id)
		}
		redirect(controller: "sessions", action: "show", id: params.id)
	}

	def validateApprovedParticipants = {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		// Check session is in the past
		if (session.date > new Date()) {
			flash.error = message(code: 'fx.flash.sessionNotStarted')
			return redirect(controller: "sessions", action: "show", id: params.id)
		}
		try {
			boolean atLeastOnePlayerUpdated = false
			session.participations.each{ participation ->
				if (participation.statusCode == Participation.Status.APPROVED.code) {
					sessionsService.updatePlayerStatus(user, participation, Participation.Status.DONE_GOOD.code, params.userLog)
					atLeastOnePlayerUpdated = true
				}
			}
			def newStatus = message(code: 'participation.status.' + Participation.Status.DONE_GOOD.code)
			if (atLeastOnePlayerUpdated) {
				flash.message = "${message(code: 'management.participations.statusUpdateOk', args: [newStatus])}"
			} else {
				flash.error = message(code: 'fx.flash.noApprovedPlayers')
			}
		} catch (Exception e) {
			log.error "Exception on status update: ${e.message}", e
			flash.error = "${message(code: 'session.show.update.error', args: [e.message])}"
			return redirect(controller: "sessions", action: "show", id:session.id)
		}
		redirect(controller: "sessions", action: "show", id: params.id)
	}

	def sendMessage = {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		if (!params.message) {
			flash.error = message(code: 'fx.flash.emptyMessage')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		def addresses = []
		def players = []
		if (params.recipients == "ALL_PARTICIPANTS") {
			session.participations.each {
				addresses << it.player.email
				players << it.player
			}
		} else if (params.recipients == "AVAILABLE_PARTICIPANTS") {
			session.participations.each { p ->
				if (p.statusCode == Participation.Status.AVAILABLE.code ||
						p.statusCode == Participation.Status.APPROVED.code || p.statusCode == Participation.Status.APPROVED_EXTRA.code) {
					addresses << p.player.email
					players << p.player
				}
			}
		} else if (params.recipients == "ONE_PARTICIPANT") {
			def player = User.get(params.recipientId)
			if (!player) {
				flash.message = message(code: 'fx.flash.mailSentToPlayers')
				return redirect(controller:"sessions", action: "show", id: session.id)
			}
			addresses << player.email
			players << player
		}
		if (addresses.size() == 0) {
			flash.error = message(code: 'fx.flash.noParticipantsToMail')
			return redirect(controller:"sessions", action: "show", id: session.id)
		}
		def title = message(code:'mail.customizedMessage.title', args:[user.username])
		def info = params.message
		info = info.replace(System.getProperty("line.separator"), "<br>" + System.getProperty("line.separator"))
		info = Jsoup.clean(info, Safelist.basic())
		def body = message(code:'mail.customizedMessage.body', args:[
			user.username,
			'' + grailsApplication.config.grails.serverURL + '/sessions/show/' + session.id,
			session,
			session.group.defaultTeams.first()
		])
		body = body.replace("BODY_STRING", info)
		int mailed = notificationService.notify(players, title, body,
				message(code: 'push.message.title', args: [user.username]), info,
				'/sessions/show/' + session.id)
		flash.message = message(code: 'fx.flash.mailSentTo', args: [mailed])
		redirect(controller:"sessions", action: "show", id: session.id)
	}

	def sendGoGoGoMessage = {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		def title = message(code:'mail.goGoGoMessage.title')
		def body = message(code:'mail.goGoGoMessage.body', args: [
			'' + grailsApplication.config.grails.serverURL + '/sessions/show/' + session.id,
			session,
			new SimpleDateFormat("HH:mm").format(session.date),
			session.locationLabel() ?: ''
		])
		def addresses = []
		session.approvedParticipants.each { player -> addresses << player.email }
		if (addresses.size() == 0) {
			flash.error = message(code: 'fx.flash.noApprovedToMail')
			return redirect(controller:"sessions", action: "show", id: session.id)
		}
		int mailed = notificationService.notify(session.approvedParticipants, title, body,
				message(code: 'push.gogogo.title'),
				message(code: 'push.gogogo.body', args: [session.toString(), new SimpleDateFormat("HH:mm").format(session.date)]),
				'/sessions/show/' + session.id, true)
		flash.message = message(code: 'fx.flash.mailSentTo', args: [mailed])
		redirect(controller:"sessions", action: "show", id: session.id)
	}
	
	/*********************************************************************************************
	 * Session compositions management
	 *********************************************************************************************/

	def addComposition = {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		if (session.group?.social) {
			return redirect(controller: "sessions", action: "show", id: session.id)
		}
		// Format (players per team, which places spots on the pitch), one or two sub-teams, and pitch chosen by the manager
		Integer playersPerTeam = params.int('playersPerTeam')
		if (playersPerTeam != null && !(playersPerTeam in 4..11)) playersPerTeam = null
		boolean singleTeam = params.singleTeam == 'true'
		Integer field = params.int('field') == 2 ? 2 : 1
		String description = "Compo #" + (session.compositions.size() + 1)
		if (playersPerTeam) description += " · " + message(code: 'fx.compo.format', args: [playersPerTeam])
		if (singleTeam) description += " · " + message(code: 'fx.compo.singleTeamShort')
		if (field == 2) description += " · " + message(code: 'fx.compo.field2')
		Composition composition = new Composition(session: session,
				description: description,
				lastUpdate: new Date(),
				lastUpdater: user,
				field: field,
				playersPerTeam: playersPerTeam,
				singleTeam: singleTeam)
		// The spots start empty, unless the manager asked to place the accepted players of that pitch at once
		if (params.autoPlace) composition.placeEligiblePlayers()
		session.addToCompositions(composition)
		if (session.save(flush: true)) {
			flash.message = message(code: 'fx.flash.compositionAdded')
			// The manager lands on the new composition, already open for editing
			return redirect(uri: "/sessions/show/" + session.id + "#edit-compo-" + composition.id)
		}
		flash.error = message(code: 'fx.flash.compositionNotAdded')
		redirect(uri: "/sessions/show/" + session.id + "#fx-compositions")
	}
	
	def updateComposition = {
		def composition = Composition.get(params.id)
		if (!composition) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'composition.label', default: 'Composition'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!composition.session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: composition.session])
		}
		
		// Update the composition
		composition.description = params["description"]
		composition.teamAName = compositionTeamName(params.teamAName)
		composition.teamBName = compositionTeamName(params.teamBName)
		composition.lastUpdate = new Date()
		composition.lastUpdater = user 
		
		// Delete all existing items
		/*composition.items.clear()
		composition.items.each { 
			composition.removeFromItems(it);
			it.delete() 
		}*/		
		def items = CompositionItem.findAllByComposition(composition)
		items.each{it.delete()}
		//composition.removeFromItems(items)		
		composition.save(flush: true)
		
		// Recreate an item for each player 
		def jsonSlurper = new JsonSlurper()
		def compoData = jsonSlurper.parseText(params["data"])
		def players = compoData['players']
		// Positions are per mille of the pitch; the players left on the bench are not sent
		List<User> eligiblePlayers = composition.eligiblePlayers
		players.each { player ->
			User placedPlayer = User.get(player['id'] as Long)
			// Only the players accepted for the composition's pitch may be on it
			if (!placedPlayer || !(placedPlayer in eligiblePlayers)) return
			CompositionItem item = new CompositionItem(player: placedPlayer, composition: composition)
			item.x = Math.max(1, Math.min(999, player['x'] as int))
			item.y = Math.max(1, Math.min(999, player['y'] as int))
			item.teamA = composition.teamAFor(item.x, item.y)
			composition.addToItems(item)
		}		
		if (composition.save()) {
			flash.message = message(code: 'fx.flash.compositionUpdated')
			def link = '' + grailsApplication.config.grails.serverURL + '/sessions/show/' + composition.session.id + '#compo-' + composition.id
			notificationService.notify(composition.session.approvedParticipants.findAll { it?.id != user.id },
					message(code: 'mail.composition.title'),
					message(code: 'mail.composition.body', args: [user.username, link, composition.session.toString()]),
					message(code: 'push.composition.title'),
					message(code: 'push.composition.body', args: [user.username, composition.session.toString()]),
					'/sessions/show/' + composition.session.id + '#compo-' + composition.id)
		} else {
			flash.error = message(code: 'fx.flash.compositionNotUpdated')
		}
		redirect(uri: "/sessions/show/" + composition.session.id + "#compo-" + composition.id)
	}
	
	def deleteComposition = {
		def composition = Composition.get(params.id)
		if (!composition) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'composition.label', default: 'Composition'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!composition.session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: composition.session])
		}
		Session session = composition.session
		session.removeFromCompositions(composition)
		composition.delete()
		flash.message = message(code: 'fx.flash.compositionDeleted')
		redirect(uri: "/sessions/show/" + session.id + "#fx-compositions")
	}
	
	/*********************************************************************************************
	 * Session rounds management
	 *********************************************************************************************/

	def addRound = {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: params.id])
		}
		if (session.group?.social) {
			return redirect(controller: "sessions", action: "show", id: session.id)
		}
		SessionRound round = new SessionRound(session: session)
		// Players and team names come from the first line-up. A match keeps the opponent side empty.
		round.fillFromLineup(session.firstComposition, session.approvedParticipants)
		session.addToRounds(round)
		if (session.save(flush: true)) {
			flash.message = message(code: 'fx.flash.roundAdded')
			return redirect(uri: "/sessions/show/" + session.id + "#edit-sheet-" + round.id)
		}
		flash.error = message(code: 'fx.flash.roundNotAdded')
		redirect(uri: "/sessions/show/" + session.id + "#fx-scoresheet")
	}

	def deleteRound = {
		def round = SessionRound.get(params.id)
		if (!round) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'round.label', default: 'Round'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!round.session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: round.session.id])
		}
		def actions = GameAction.findAllBySessionRound(round)
		actions.each{it.delete()}
		def session = round.session
		session.removeFromRounds(round)
		if (!session.save()) {
			flash.error = message(code: 'fx.flash.roundNotRemoved')
			return redirect(controller:"sessions", action: "show", id: session.id)
		}
		round.delete()
		flash.message = message(code: 'fx.flash.roundDeleted')
		redirect(uri: "/sessions/show/" + session.id + "#fx-scoresheet")
	}

	def updateRound = {
		def round = SessionRound.get(params.id)
		if (!round) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'round.label', default: 'Round'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!round.session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: round.session.id])
		}
		def session = round.session
		def sheet
		try {
			sheet = new JsonSlurper().parseText(params.data ?: '')
		} catch (ignored) {
			flash.error = message(code: 'fx.flash.roundNotUpdated', args: [''])
			return redirect(uri: "/sessions/show/" + session.id + "#fx-sheet-" + round.id)
		}
		round.teamAName = compositionTeamName(params.teamAName)
		round.teamBName = compositionTeamName(params.teamBName)
		// Replace the teams and every goal or point
		round.actions?.clear()
		(round.playersForTeamA?.toList() ?: []).each { round.removeFromPlayersForTeamA(it) }
		(round.playersForTeamB?.toList() ?: []).each { round.removeFromPlayersForTeamB(it) }
		round.save(flush: true)
		Set<Long> allowed = (session.approvedParticipants ?: []).collect { it.id } as Set
		(sheet.players ?: []).each { player ->
			User placed = User.get(player.id as Long)
			if (!placed || !(placed.id in allowed)) return
			boolean teamA = player.team == 'a'
			boolean teamB = player.team == 'b'
			if (teamA) round.addToPlayersForTeamA(placed)
			else if (teamB) round.addToPlayersForTeamB(placed)
			else return
			sheetScore(player.score).times {
				new GameAction(sessionRound: round, mainContributor: placed).save()
			}
		}
		def unattributed = sheet.unattributed ?: [:]
		sheetScore(unattributed.a).times {
			new GameAction(sessionRound: round, mainContributor: null, forFirstTeamIfOrphelin: true).save()
		}
		sheetScore(unattributed.b).times {
			new GameAction(sessionRound: round, mainContributor: null, forFirstTeamIfOrphelin: false).save()
		}
		if (round.save()) {
			flash.message = message(code: 'fx.flash.roundUpdated')
			def link = '' + grailsApplication.config.grails.serverURL + '/sessions/show/' + session.id + '#fx-sheet-' + round.id
			notificationService.notify(session.approvedParticipants.findAll { it?.id != user.id },
					message(code: 'mail.round.title'),
					message(code: 'mail.round.body', args: [user.username, link, session.toString()]),
					message(code: 'push.round.title'),
					message(code: 'push.round.body', args: [user.username, session.toString()]),
					'/sessions/show/' + session.id + '#fx-sheet-' + round.id)
		} else flash.error = message(code: 'fx.flash.roundNotUpdated', args: [round.errors])
		redirect(uri: "/sessions/show/" + session.id + "#fx-sheet-" + round.id)
	}

	def duplicateRound = {
		def oldRound = SessionRound.get(params.id)
		if (!oldRound) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'round.label', default: 'Session'), params.id])}"
			return redirect(controller: "sessions", action: "list")
		}
		def user = request.currentUser
		if (!oldRound.session.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfSession')
			return redirect(controller: "sessions", action: "show", params: [id: oldRound.session.id])
		}
		def session = oldRound.session
		SessionRound newRound = new SessionRound(session: session, teamAName: oldRound.teamAName, teamBName: oldRound.teamBName)
		for (User p in oldRound.playersForTeamA) {
			newRound.addToPlayersForTeamA(p)
		}
		for (User p in oldRound.playersForTeamB) {
			newRound.addToPlayersForTeamB(p)
		}
		session.addToRounds(newRound)
		if (session.save(flush: true)) {
			flash.message = message(code: 'fx.flash.roundDuplicated')
			return redirect(uri: "/sessions/show/" + session.id + "#edit-sheet-" + newRound.id)
		}
		flash.error = message(code: 'fx.flash.roundNotDuplicated')
		redirect(uri: "/sessions/show/" + session.id + "#fx-scoresheet")
	}

	/*********************************************************************************************
	 * Team management
	 *********************************************************************************************/
	
	def changeTeamLogoSuccess = {
		flash.message = message(code: 'fx.flash.logoUploaded')
		redirect(controller:"teams", action: "show", id: params.id)
	}

	def changeTeamLogoError = {
		flash.message = message(code: 'fx.flash.logoNotUploaded', args: [flash.message])
		redirect(controller:"teams", action: "show", id: params.id)
	}

	def updateMembership = {
		Membership ms = Membership.get(params.id)
		if (!ms) {
			flash.error = message(code: 'fx.flash.membershipNotFound')
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		if (!ms.team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: ms.team.id)
		}
		ms.feesUpToDate = 'UpToDate' == params.feesUpToDate
		ms.regularForTraining = 'Regular' == params.regularForTraining
		ms.regularForCompetition = 'Regular' == params.regularForCompetition
		if (!ms.save()) {
			flash.error = message(code: 'fx.flash.membershipNotUpdated', args: [ms.errors])
		} else {
			flash.message = message(code: 'fx.flash.membershipUpdated')
		}
		redirect(controller:"teams", action: "show", id: ms.team.id, params: [mode: 'members'])
	}

	def updateAllMemberships = {
		Team team = Team.get(params.id)
		if (!team) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'team.label', default: 'Team')])}"
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		if (!team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: team.id)
		}
		team.memberships.each { ms ->
			if (params.with == 'cotizOk') ms.feesUpToDate = true
			if (params.with == 'cotizKo') ms.feesUpToDate = false
			if (params.with == 'regularForCompetition') ms.regularForCompetition = true
			if (params.with == 'regularForTraining') ms.regularForTraining = true
			if (params.with == 'touristForCompetition') ms.regularForCompetition = false
			if (params.with == 'touristForTraining') ms.regularForTraining = false
			if (!ms.save()) {
				flash.error = message(code: 'fx.flash.membershipNotUpdatedFor', args: [ms.username, ms.errors])
				return redirect(controller:"teams", action: "show", id: team.id)
			}
		}
		flash.message = message(code: 'fx.flash.membershipsUpdated')
		redirect(controller:"teams", action: "show", id: team.id, params: [mode: 'members'])
	}

	def removeMembership = {
		Membership ms = Membership.get(params.id)
		Team team = ms.team
		User player = ms.user
		if (!ms) {
			flash.error = message(code: 'fx.flash.membershipNotFound')
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		if (!ms.team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: ms.team.id)
		}
		def teamId = team.id
		try {
			team.removeFromMemberships(ms)
			player.removeFromMemberships(ms)
			team.save()
			player.save()
			mailerService.mail(player.email, message(code:'management.membership.remove.mail.title'),
			message(code:'management.membership.remove.mail.body', args: [user.username, team.name]))
			flash.message = message(code: 'fx.flash.membershipRemoved')
		} catch (Exception e) {
			flash.error =message(code: 'fx.flash.membershipNotRemoved') + e.getMessage()
		}
		redirect(controller:"teams", action: "show", id: teamId, params: [mode: 'members'])
	}

	def showAttendanceSheet() {
		def STOUFIX_MAGIC_NUMBER = "6"
		User user = request.currentUser
		Team team = Team.get(params.id)
		if (!team) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'team', default: 'Team'), params.id])}"
			return redirect(controller:"teams", action: "list")
		}
		if (!team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: team.id)
		}
		if (!params.valueToDispatch) {
			params.valueToDispatch = STOUFIX_MAGIC_NUMBER
		}
		def data = [:]
		def sessions = []
		SessionGroup group = SessionGroup.get(params.groupId)
		if (group) {
			sessions = group.sessions
			def players = team.members
			def totalByPlayer = [:]
			for (Session s : sessions) {
				def participants = s.getParticipantsEligibleForAttendanceSheet()
				for (User player : players) {
					def playerValues = data[player.name]
					if (!playerValues) {
						playerValues = []
						data[player.name] = playerValues
					}
					if (!totalByPlayer[player.name]) {
						totalByPlayer[player.name] = 0
					}
					def playerValueToDisplay = ""
					if (player in participants) {
						def playerValue = ((Float)(Integer.parseInt(params.valueToDispatch) / participants.size())).round(2)
						def status = message(code: "participation.status." + s.getParticipationOf(player.username).statusCode)
						playerValueToDisplay = "" + playerValue.toString() + " (" + status.getChars()[0] + ")"
						totalByPlayer[player.name] = totalByPlayer[player.name] + 1
					}
					playerValues << playerValueToDisplay
				}
			}
			for (User player : players) {
				def playerValues = data[player.name]
				def total = totalByPlayer[player.name]
				if (total > 0) {
					data[player.name] << total
				} else {
					data.remove(player.name)
				}
			}
		}
		render(view: 'attendanceSheet', model: [team: team, sessions: sessions, data: data])
	}

	def editBlogEntry = {
		Team team = Team.get(params.teamId)
		if (!team) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'team.label', default: 'Team'), params.teamId])}"
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		if (!team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: team.id)
		}
		render(view: '../manager/blogEntryForm', model: [team: team, blogEntry: params.id ? BlogEntry.get(params.id) : null])
	}

	def saveBlogEntry() {
		Team team = Team.get(params.teamId)
		if (!team) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'team.label', default: 'Team'), params.teamId])}"
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		if (!team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: team.id)
		}
		BlogEntry be
		// Update an existing blog entry
		if (params.id) {
			be = BlogEntry.get(params.id)
			be.lastUpdater = user
			be.lastUpdate = new Date()
		}
		// Create a new blog entry
		else {
			be = new BlogEntry(user: user, team: team, date: new Date())
			def addresses = []
		}
		be.title = params.title
		be.sticky = (params.sticky ? true : false)
		// TODO need to clean user input ?
		be.body = params.body
		if (!be.save()) {
			flash.error = message(code: 'fx.flash.blogNotSaved', args: [be.errors])
			redirect(controller:"teams", action: "show", id: team.id)
		} else {
			flash.message = message(code: 'fx.flash.blogSaved')
		}
		// If the save was a creation and the user wants to mail members...
		if (!params.id && params.mailAllMembers) {
			def link = createLink(controller: 'teams', action: 'displayBlogEntry', id: be.id, absolute: true)
			def body = message(code:'mails.newBlogEntry.body', args:[user.username, team, link])
			int mailed = notificationService.notify(team.members, be.title, body,
					message(code: 'push.blog.title', args: [be.title]),
					message(code: 'push.blog.body', args: [user.username, team.toString()]), link)
			flash.message = message(code: 'fx.flash.blogSavedAndMailed', args: [mailed])
		}
		redirect(controller:"teams", action: "show", id: team.id)
	}

	def deleteBlogEntry() {
		BlogEntry be = BlogEntry.get(params.id)
		if (!be) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'blogEntry'), params.id])}"
			return redirect(controller: "teams", action: "list")
		}
		def user = request.currentUser
		def team = be.getTeam()
		if (!team.isManagedBy(user.username)) {
			flash.error = message(code: 'fx.flash.notManagerOfTeam')
			return redirect(controller:"teams", action: "show", id: team.id)
		}
		be.delete()
		// Decrement posts counters for participants
		for (BlogComment comment : be.comments) {
			comment.user.setCommentCounter(comment.user.commentCounter - 1)
		}
		flash.message = message(code: 'fx.flash.blogDeleted')
		redirect(controller:"teams", action: "show", id: team.id)
	}

	/** A goal or point count typed from the scoresheet, kept between 0 and 99. */
	private int sheetScore(value) {
		int score
		try {
			score = value as int
		} catch (ignored) {
			return 0
		}
		return Math.max(0, Math.min(99, score))
	}

	/** Short sub-team name typed by the manager. Blank becomes none. */
	private String compositionTeamName(value) {
		String name = value?.toString()?.replaceAll('\\s+', ' ')?.trim()
		if (!name) return null
		return name.length() > 40 ? name.substring(0, 40) : name
	}
}
