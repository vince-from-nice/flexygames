package flexygames

import grails.gorm.transactions.Transactional

import java.time.ZoneId

class SessionController {

	def participationService

	def guestPlayerService

	def notificationService

	def votingService

	def forumService
	
	def oldForecastService

	///////////////////////////////////////////////////////////////////////////////////////////////
	// Following actions are not transactional and not restricted to authenticated users
	///////////////////////////////////////////////////////////////////////////////////////////////

	def index = { redirect(action:"list") }

	def home = { redirect(action:"list") }

	/**
	 * Sessions to come or past ones, of all teams or of one team, and optionally of one session group of that team.
	 * The choices are kept in the HTTP session, so that coming back to the list keeps them.
	 */
	def list() {
		params.max = Math.min(params.max ? params.int('max') : 20, 100)
		int offset = params.int('offset') ?: 0

		// Links of the statistics and player pages still name a group or a team the former way
		if (params.filteredSessionGroup) {
			SessionGroup incomingGroup = params.filteredSessionGroup.toString().isLong()
					? SessionGroup.get(params.long('filteredSessionGroup')) : null
			Team incomingTeam = incomingGroup?.defaultTeams?.find { it }
			params.team = incomingTeam ? incomingTeam.id.toString() : 'all'
			params.group = params.filteredSessionGroup
		} else if (params.filteredTeam) {
			params.team = params.filteredTeam
		}
		if (params.period in ['up', 'past']) session.fxPeriod = params.period
		if (params.team) {
			session.fxTeam = params.team
			session.fxGroup = null
		}
		if (params.containsKey('group')) session.fxGroup = params.long('group') ?: null

		String period = session.fxPeriod ?: 'up'
		String team = session.fxTeam ?: 'all'
		if (team == 'mine') team = 'all'
		List<Team> teams = Team.list().sort { it.name?.toLowerCase() }
		Team selectedTeam = null
		if (team != 'all') {
			selectedTeam = team.isLong() ? Team.get(team as Long) : null
			if (!selectedTeam) team = 'all'
		}

		Collection<SessionGroup> groups = selectedTeam ? (selectedTeam.sessionGroups ?: []) : []
		groups = groups.sort { it.name?.toLowerCase() }
		// The group list is only offered for one team: a group kept from another filter would hide sessions with no way to clear it
		if (!selectedTeam) session.fxGroup = null
		SessionGroup group = session.fxGroup ? groups.find { it.id == session.fxGroup } : null

		Collection<SessionGroup> scope = group ? [group] : groups
		boolean filterByGroups = group || team != 'all'
		// A chosen group is usually a past season: show all of its sessions, without the coming/past split
		boolean filterByPeriod = !group
		Date now = new Date()
		def sessionList = []
		long total = 0
		if (!filterByGroups || scope) {
			sessionList = Session.createCriteria().list(max: params.max, offset: offset) {
				if (filterByGroups) 'in'('group', scope)
				if (filterByPeriod) {
					if (period == 'past') lt('date', now) else ge('date', now)
				}
				order('date', (!filterByPeriod || period == 'past') ? 'desc' : 'asc')
			}
			total = sessionList.totalCount
		}
		[sessionInstanceList: sessionList, sessionListSize: total, period: period, team: team, teams: teams,
		 selectedTeam: selectedTeam, groups: groups, currentSessionGroup: group]
	}

	def show() {
		def currentUser = request.currentUser
		Session session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}

		// Prepare data about participants
		def allPlayers = session.participations*.player
		if (allPlayers.size() > 0) {
			// Since Participation.compareTo() is smart there is nothing special to do about sorting

			// Prepare data about memberships of participants (for feesUpToDate)
			Team defaultTeam = session.group.defaultTeams.first()
			// Fetch membership of all users of the session in one shot
			def allMembershipsForCurrentSession = Membership.findAllByTeamAndUserInList(defaultTeam, allPlayers)

			allMembershipsForCurrentSession.each { membership ->
				def player = allPlayers.find { it == membership.user }
				player.membershipInCurrentSession = membership
			}

			// Prepare data about teams of participants
			def allMembershipsForAnySession = Membership.findAllByUserInList(allPlayers)
			// The previous request has fetched memberships of all players in one shot, now dispatch associated teams into their relative players
			allMembershipsForAnySession.each { membership ->
				def player = allPlayers.find { it == membership.user }
				player.teamsInCurrentSession << membership.team
			}
		}

		// Prepare data about carpooling
		def approvedCarpoolRequestIds = '['
		def relatedCarpoolProposalIds = '['
		def relatedSeatIndexes = '['
		def relatedPickupTimes = '['
		def seatIndex = 1
		session.carpoolRequests.each { request ->
			if (request.driver) {
				approvedCarpoolRequestIds += request.id + ', '
				relatedCarpoolProposalIds += request.driver.id + ', '
				relatedSeatIndexes += seatIndex++ + ', '
				relatedPickupTimes += '\'' + request.pickupTime + '\', '
			}
		}
		if (approvedCarpoolRequestIds.endsWith(', ')) {
			approvedCarpoolRequestIds = approvedCarpoolRequestIds.substring(0, approvedCarpoolRequestIds.length() - 2)
			relatedCarpoolProposalIds = relatedCarpoolProposalIds.substring(0, relatedCarpoolProposalIds.length() - 2)
			relatedSeatIndexes = relatedSeatIndexes.substring(0, relatedSeatIndexes.length() - 2)
			relatedPickupTimes = relatedPickupTimes.substring(0, relatedPickupTimes.length() - 2)
		}
		approvedCarpoolRequestIds += ']'
		relatedCarpoolProposalIds += ']'
		relatedSeatIndexes += ']'
		relatedPickupTimes += ']'

		// Prepare data about votes of participants (move it to the Vote domain class) ?
		def currentVotes = null
		def participantsByScore = []
		def votingPlayers = session.approvedParticipants
		if (votingPlayers.size() > 0) {
			// Fetch all relevant votes in one query
			def allVotes = Vote.findAllBySessionAndPlayerInList(session, votingPlayers)
			votingPlayers.each { player ->
				int score = 0
				//def votes = Vote.findAllBySessionAndPlayer(session, player)
				def votes = allVotes.grep { it.player == player }
				votes.each { vote -> score += vote.score }
				player.scoreInCurrentSession = score
				participantsByScore << player
				participantsByScore.sort { it.scoreInCurrentSession }
			}
			if (currentUser) {
				currentVotes = [:]
				def votes = allVotes.grep { it.user == currentUser }
				votes.each { vote ->
					if (vote.score == 3) currentVotes.put('firstPositive', vote.player)
					else if (vote.score == 2) currentVotes.put('secondPositive', vote.player)
					else if (vote.score == 1) currentVotes.put('thirdPositive', vote.player)
					else if (vote.score == -3) currentVotes.put('firstNegative', vote.player)
					else if (vote.score == -2) currentVotes.put('secondNegative', vote.player)
					else if (vote.score == -1) currentVotes.put('thirdNegative', vote.player)
				}
			}
		}

		// Prepare data about tasks
		def tasksByTypeCode = [:]
		session.tasks.each {
			if (tasksByTypeCode[it.type.code]) tasksByTypeCode[it.type.code] += it
			else tasksByTypeCode[it.type.code] = [it]
		}

		// Enhance texts of comments
		session.comments.each { comment ->
			forumService.enhanceText(comment)
		}

		// Get the day of week (as int) for the Windy widget
		//def dayOfTheWeek = java.text.SimpleDateFormat('E').format(session.date)

		render(view: 'show',
				model: [sessionInstance          : session, participantsByScore: participantsByScore.reverse(), currentVotes: currentVotes,
						approvedCarpoolRequestIds: approvedCarpoolRequestIds, relatedCarpoolProposalIds: relatedCarpoolProposalIds,
						relatedSeatIndexes       : relatedSeatIndexes, relatedPickupTimes: relatedPickupTimes, tasksByTypeCode: tasksByTypeCode])
	}

	// TODO remake the grails file uploader plugin
	/*def showAvatar = {
		def file = new File(params.path)
		if (file.exists()) {
			log.debug "Serving file path=${params.path} to ${request.remoteAddr}"
			response.setContentType("application/octet-stream")
			response.setHeader("Content-disposition", "${params.contentDisposition}; filename=${file.name}")
			response.outputStream << file.readBytes()
			return
		} else {
			def msg = messageSource.getMessage("fileupload.download.filenotfound", [params.path] as Object[], request.locale)
			log.error msg
			flash.message = msg
			redirect controller: params.errorController, action: params.errorAction
			return
		}
	}*/

	///////////////////////////////////////////////////////////////////////////////////////////////
	// Following actions are transactional (explicitly or via the use of a service)
	// and restricted to authenticated users (via Shiro interceptor)
	///////////////////////////////////////////////////////////////////////////////////////////////

	def update() {
		Participation participation = Participation.get(params.id)
		if (!participation) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Participation'), params.id])}"
			return redirect(action: "list")
		}
		try {
			participationService.updateParticipation(request.currentUser, participation, params.statusCode, params.userLog)
			def newStatus = message(code: 'participation.status.' + params.statusCode)
			flash.message = "${message(code: 'session.show.update.success', args: [newStatus])}"
		} catch (Exception e) {
			log.error "Exception on status update: ${e.message}", e
			flash.error = "${message(code: 'session.show.update.error', args: [e.message])}"
			return redirect(action: "show", id:participation.session.id)
		}

		// If user comes from another page (such as the homepage or mySessions) we redirect to it
		String referer =  request.getHeader('referer')
		if (referer && !referer.contains("/session/show") && !referer.contains("/sessions/show")) {
			// Maybe adding a salt parameter solve the issue with Chrome under Android
			return redirect(url:referer + (referer.contains('?') ? '&' : '?') + "salt=" + UUID.randomUUID().toString())
		}
		// Else we redirect to the session page
		return redirect(action: "show", id:participation.session.id)
	}

	def join(){
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		try  {
			participationService.joinSession(request.currentUser, session)
			flash.message = "${message(code: 'session.show.participants.join.success')}"
		} catch (Exception e) {
			flash.error = e.message
			log.warn flash.error
		}
		redirect(action: "show", id: params.id)
	}

	/** A player of the session brings a friend who has no account, as one of the shared guest accounts */
	def addGuest() {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		try {
			def participation = guestPlayerService.addGuest(request.currentUser, session, params.guestName)
			flash.message = message(code: 'fx.guest.added', args: [participation.playerName()])
		} catch (Exception e) {
			flash.error = e.message
		}
		redirect(action: "show", id: session.id, fragment: "fx-participants")
	}

	/** The player who brought a guest, or a manager, takes him out of the session */
	def removeGuest() {
		def participation = Participation.get(params.id)
		if (!participation) {
			flash.error = message(code: 'fx.flash.participationNotFound')
			return redirect(action: "list")
		}
		def sessionId = participation.session.id
		String name = participation.playerName()
		try {
			guestPlayerService.removeGuest(request.currentUser, participation)
			flash.message = message(code: 'fx.guest.removed', args: [name])
		} catch (Exception e) {
			flash.error = e.message
		}
		redirect(action: "show", id: sessionId, fragment: "fx-participants")
	}

	// Used by the mails sent by reminders (here the id is for the session, not for the participation like it is in the original method)
	def updateFromMail() {
		User user = request.currentUser
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		Participation participation = Participation.findBySessionAndPlayer(session, user)
		if (!participation) {
			flash.error = message(code: 'fx.flash.participationNotFound')
			return redirect(action: "list")
		}
		try {
			participationService.updateParticipation(user, participation, params.statusCode, '')
			def newStatus = message(code: 'participation.status.' + params.statusCode)
			flash.message = "${message(code: 'session.show.update.success', args: [newStatus])}"
		} catch (Exception e) {
			flash.error = "${message(code: 'session.show.update.error', args: [e.message])}"
			return redirect(action: "show", id:participation.session.id)
		}
		return redirect(action: "show", id: participation.session.id)
	}

	def vote() {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		try  {
			votingService.vote(session, request.currentUser, params)
			flash.votingMessage = "Your vote has been taken into account."
		} catch (Exception e) {
			flash.votingError = "${message(code: 'session.show.votes.update.error', args: [e.message])}"
			return redirect(action: "show", id: session.id, fragment: "votingArea")
		}
		redirect(action: "show", id:session.id, fragment: "votingArea")
	}

	def post () {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		def comment
		try {
			comment = forumService.postSessionComment(request.currentUser, session, params.comment, params.format == 'html')
			flash.message = message(code: 'fx.flash.commentPosted')
		} catch (Exception e) {
			log.error "Exception posting session comment: ${e.message}", e
			flash.error = "${message(code: 'session.show.comments.update.error', args: [e.message])}"
			return redirect(action: "show", id: session.id)
		}
		redirect(action: "show", id:session.id, fragment: "comment" + comment.id)
	}

	def editComment() {
		if (!request.post) return methodNotAllowed()
		def comment = SessionComment.get(params.id)
		if (!comment) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.show.comments'), params.id])}"
			return redirect(action: "list")
		}
		Long sessionId = comment.session.id
		Long commentId = comment.id
		try {
			forumService.editSessionComment(request.currentUser, comment, params.comment, params.format == 'html')
			flash.message = "${message(code: 'session.show.comments.edit.done')}"
		} catch (Exception e) {
			flash.error = "${message(code: 'session.show.comments.update.error', args: [e.message])}"
		}
		redirect(action: "show", id: sessionId, fragment: "comment" + commentId)
	}

	def deleteComment() {
		if (!request.post) return methodNotAllowed()
		def comment = SessionComment.get(params.id)
		if (!comment) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session.show.comments'), params.id])}"
			return redirect(action: "list")
		}
		Long sessionId = comment.session.id
		Long commentId = comment.id
		try {
			forumService.deleteSessionComment(request.currentUser, comment)
			flash.message = "${message(code: 'session.show.comments.delete.done')}"
		} catch (Exception e) {
			flash.error = "${message(code: 'session.show.comments.delete.error', args: [e.message])}"
			return redirect(action: "show", id: sessionId, fragment: "comment" + commentId)
		}
		redirect(action: "show", id: sessionId, fragment: "comments")
	}

	// Writes the 405 body itself: an empty error status makes Tomcat dispatch to the error page,
	// which runs the security check again without a database session.
	private methodNotAllowed() {
		response.setHeader('Allow', 'POST')
		render(status: 405, text: 'Method Not Allowed')
	}

	def watch() {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		try {
			def wantToWatch = params.watch != null
			forumService.watchSessionComments(request.currentUser, session, wantToWatch)
			if (wantToWatch) {
				flash.message = message(code: 'fx.flash.watching')
			} else {
				flash.message = message(code: 'fx.flash.notWatching')
			}
		} catch (Exception e) {
			flash.error = e.message
		}
		redirect(action: "show", id: session.id)
	}

	@Transactional
	def addCarpoolProposal() {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		CarpoolProposal proposal = new CarpoolProposal(session: session, driver: request.currentUser, freePlaceNbr: params.freePlaceNbr,
				carDescription: params.carDescription, rdvDescription: params.rdvDescription)
		if (!proposal.save()) {
			flash.error = message(code: 'fx.flash.carpoolProposalNotSaved') + proposal.errors
		} else {
			flash.message = message(code: 'fx.flash.carpoolProposalSaved')
		}
		redirect(action: "show", id: session.id)
	}

	@Transactional
	def addCarpoolRequest() {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		User enquirer = request.currentUser
		CarpoolRequest ride = new CarpoolRequest(session: session, enquirer: enquirer, pickupLocation: params.pickupLocation, pickupTimeRange: params.pickupTimeRange)
		if (!ride.save()) {
			flash.error = message(code: 'fx.flash.carpoolRequestNotSaved') + ride.errors
		} else {
			flash.message = message(code: 'fx.flash.carpoolRequestSaved')
			def link = '' + grailsApplication.config.grails.serverURL + '/session/show/' + session.id + '#fx-carpool'
			def place = ride.pickupLocation?.trim()
			def mailBody = place
					? message(code: 'mail.carpoolRequest.bodyWithPlace', args: [enquirer.username, link, session.toString(), place])
					: message(code: 'mail.carpoolRequest.body', args: [enquirer.username, link, session.toString()])
			notificationService.notify(session.approvedParticipants.findAll { it?.id != enquirer?.id },
					message(code: 'mail.carpoolRequest.title'), mailBody,
					message(code: 'push.carpool.title'),
					message(code: 'push.carpool.body', args: [enquirer.username, session.toString()]),
					'/session/show/' + session.id + '#fx-carpool')
		}
		redirect(action: "show", id: session.id)
	}

	@Transactional
	def removeCarpoolProposal() {
		def proposal = CarpoolProposal.get(params.id)
		if (proposal.driver != request.currentUser && !proposal.session.isManagedBy(request.currentUser.username)) {
			flash.error = message(code: 'fx.flash.carpoolProposalRemoveDenied')
			return redirect(action: "show", id: proposal.session.id)
		}
		proposal.approvedRequests.toArray().each{proposal.removeFromApprovedRequests(it)}
        proposal.save()
		proposal.delete()
		flash.message = message(code: 'fx.flash.carpoolProposalRemoved')
		redirect(action: "show", id: proposal.session.id)
	}

	@Transactional
    def cancelAllCarpoolAcceptances() {
        def proposal = CarpoolProposal.get(params.id)
        if (proposal.driver != request.currentUser && !proposal.session.isManagedBy(request.currentUser.username)) {
            flash.error = message(code: 'fx.flash.carpoolProposalResetDenied')
            return redirect(action: "show", id: proposal.session.id)
        }
		proposal.approvedRequests.each{it.pickupTime = ''}
		proposal.approvedRequests.toArray().each{proposal.removeFromApprovedRequests(it)}
        proposal.save()
        flash.message = message(code: 'fx.flash.carpoolProposalReset')
        redirect(action: "show", id: proposal.session.id)
    }

	@Transactional
	def removeCarpoolRequest() {
		def cpr = CarpoolRequest.get(params.id)
		if (cpr.enquirer != request.currentUser && !request.session.isManagedBy(request.currentUser.username)) {
			flash.error = message(code: 'fx.flash.carpoolRequestRemoveDenied')
			return redirect(action: "show", id: cpr.session.id)
		}
		cpr.delete()
		flash.message = message(code: 'fx.flash.carpoolRequestRemoved')
		redirect(action: "show", id: cpr.session.id)
	}

	@Transactional
	def updateCarpoolProposal() {
		CarpoolProposal proposal = CarpoolProposal.get(params.id)
		if (proposal.driver != request.currentUser && !proposal.session.isManagedBy(request.currentUser.username)) {
			flash.error = message(code: 'fx.flash.carpoolProposalUpdateDenied')
			return redirect(action: "show", id: proposal.session.id)
		}
		proposal.approvedRequests.clear()
		def approvedRequestIds = params.approvedRequestIds.split(',')
		def seatIndexes = params.seatIndexes.split(',')
		for (int i = 0; i < approvedRequestIds.length; i++) {
			CarpoolRequest request = CarpoolRequest.get(approvedRequestIds[i])
			if (request) {
				request.pickupTime = params['pickupTimeForProposal' + params.id + "Seat" + (seatIndexes[i])]
				proposal.addToApprovedRequests(request)
			}
		}
		if (proposal.save()) {
			flash.message = message(code: 'fx.flash.carpoolProposalUpdated')
		} else {
			flash.error = message(code: 'fx.flash.carpoolProposalNotUpdated') + proposal.errors
		}
		redirect(action: "show", id: proposal.session.id)
	}

	@Transactional
	def addTask() {
		def session = Session.get(params.id)
		if (!session) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'session', default: 'Session'), params.id])}"
			return redirect(action: "list")
		}
		if (session.date < new Date()) {
			flash.error = "${message(code: 'tooLateForThatAction')}"
			return redirect(action: "show", id: session.id)
		}
		TaskType taskType = TaskType.findByCode(params.newTaskCode)
		if (!taskType) {
			flash.error = message(code: 'fx.flash.taskTypeNotFound') + params.newTaskCode
			return redirect(action: "show", id: session.id)
		}
		Task task = Task.findByTypeAndSessionAndUser(taskType, session, request.currentUser)
		if (task) {
			flash.error = "${message(code: 'session.show.tasks.alreadyAssigned')}"
			return redirect(action: "show", id: session.id)
		}
		task = new Task(type: taskType, session: session, user: request.currentUser)
		if (task.save()) {
			flash.message = message(code: 'fx.flash.taskSaved')
		} else {
			flash.error = message(code: 'fx.flash.taskNotSaved') + task.errors
		}
		redirect(action: "show", id: task.session.id)
	}

	@Transactional
	def deleteTask() {
		def task = Task.get(params.id)
		if (!task) {
			flash.error = "${message(code: 'default.not.found.message', args: [message(code: 'task', default: 'Task'), params.id])}"
			return redirect(action: "list")
		}
		if (task.user != request.currentUser && !task.session.isManagedBy(request.currentUser.username)) {
			flash.error = "${message(code: 'youAreNotAuthorized')}"
			return redirect(action: "list")
		}
		task.delete()
		flash.message = message(code: 'fx.flash.taskRemoved')
		redirect(action: "show", id: task.session.id)
	}
}
