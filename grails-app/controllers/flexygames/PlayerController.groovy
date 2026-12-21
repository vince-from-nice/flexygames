package flexygames


import grails.converters.JSON
import grails.gorm.transactions.Transactional

import java.util.regex.Matcher

import org.apache.shiro.crypto.hash.Sha512Hash

class PlayerController {

	def mailerService

	def userStatsService

	def calendarService
	
	def index() { redirect(action:"list") }

	def home() { redirect(action:"list") }

	def list() {
		if (!params.max || params.max == 'null') params.max = 20
		params.max = Math.min(params.max ? params.int('max') : 20, 100)
		if(!params.sort) params.sort = "username"
		if(!params.order) params.order = "asc"
		def users = User.listRegistered(params)
		def total = User.countRegistered()
		if (params.sort == "username") {
			if (!params.first) params.first = ''
			String prefix = params.first + "%"
			def registered = User.where { (guest == null || guest == false) && username =~ prefix }
			users = registered.list(params)
			total = registered.count()
		}
//		if (params.sort == "firstName") {
//			users = User.findAllByFirstNameIlike(params.first + "%", params)
//			total = User.countByFirstNameIlike(params.first + "%")
//		} else if (params.sort == "lastName") {
//			users = User.findAllByLastNameIlike(params.first + "%", params)
//			total = User.countByLastNameIlike(params.first + "%")
//		} else if (params.sort == "company") {
//			users = User.findAllByCompanyIlike(params.first + "%", params)
//			total = User.countByCompanyIlike(params.first + "%")
//		} else if (params.sort == "city") {
//			users = User.findAllByCityIlike(params.first + "%", params)
//			total = User.countByCityIlike(params.first + "%")
//		} 
		[playerInstanceList: users, playerInstanceTotal: total]
	}

	def jsonList() {
		def users = User.listRegistered(sort: 'username', order: 'asc')
		def json = []
		users.each { u ->
			json << [id: u.id, username: u.username]
		}
		render  json as JSON
	}

	/** Suggestions for the player pickers: login, first name or last name. */
	def search() {
		def users = User.searchRegistered(params.q)
		render users.collect { u ->
			[id: u.id, username: u.username, firstName: u.firstName ?: '', lastName: u.lastName ?: '']
		} as JSON
	}

	def show() {
		def playerInstance = User.get(params.id)
		if (!playerInstance) {
			flash.message = "${message(code: 'default.not.found.message', args: [message(code: 'player.label', default: 'Player'), params.id])}"
			redirect(action: "list")
		}
		else {
			def activityParams = [max: (params.max ? params.max : 10), offset: params.offset]
			render(view: 'show', model: [
					playerInstance: playerInstance,
					userParticipations: userStatsService.getActiveParticipations(playerInstance, activityParams),
					activityTotal: userStatsService.countAllActiveParticipations(playerInstance)
			])
		}
	}

	def stats() {
		def player = User.get(params.id)
		if (!player) {
			flash.message = "${message(code: 'default.not.found.message', args: [message(code: 'player.label', default: 'Player'), params.id])}"
			redirect(action: "list")
		}
		else {
			if (params.groupId) {
				def SessionGroup group = SessionGroup.get(params.groupId)
				if (!group) {
					flash.message = "${message(code: 'default.not.found.message', args: [message(code: 'player.label', default: 'Player'), params.id])}"
				}
				def userParticipations = group ? userStatsService.getEffectiveParticipationsBySessionGroup(player, group) : []
				return render(view: 'statsForGroup', model: [playerInstance: player, group: group, userParticipations: userParticipations])
			} else {
				// Prepare all data for user statistics
				def userStats = userStatsService.getUserStats(player)
				return [userStats:userStats]
			}
		}
	}

	def register() {}

	@Transactional
	def save () {
		User user = new User(params)
		if (params.botChalenge != "21") {
			flash.error = message(code: 'fx.flash.botAnswerWrong')
			return render(view: "register", model: [user: user])
		}
		User similarUser = User.findByUsernameIlike(params.username.toLowerCase())
		if (similarUser) {
			flash.error = "${message(code:'register.similarUsernameAlreadyExists', args: [similarUser.username])}"
			return render(view: "register", model: [user: user])
		}
		similarUser = User.findByEmailIlike(params.email.toLowerCase())
		if (similarUser) {
			flash.error = "${message(code:'register.similarEmailAlreadyExists', args: [similarUser.email])}"
			return render(view: "register", model: [user: user])
		}
		
		Matcher m = User.USERNAME_VALID_CHARS.matcher(params.username)
		if (!m.matches()) {
			flash.error = "${message(code: 'register.invalidUsername')}"
			return render(view: "register", model: [user: user])
		}
		if (!params.password || params.password.length() < 4) {
			flash.error = "${message(code: 'register.invalidPassword')}"
			return render(view: "register", model: [user: user])
		}
		Team team = null
		if (params.teamId) {
			team = Team.get(params.teamId)
			if (!team) {
				flash.error = message(code: 'fx.flash.teamIdNotFound', args: [params.teamId])
				return render(view: "register", model: [user: user])
			}
		}
		user.passwordHash = new Sha512Hash(params.password).toHex()
		user.firstName = params.firstName
		user.email = params.email.toLowerCase()
		user.registrationDate = new Date()
		user.addToRoles(Role.findByName("Player"))
		if (team) {
			Membership ms = new Membership(user: user, team: team, manager: false,
					regularForTraining: true,
					regularForCompetition: false)
			user.addToMemberships(ms)
		}
		if (!user.save()) {
			flash.error = "${message(code: 'register.failed')}"
			return render(view: "register", model: [user: user])
		}
		flash.message = "${message(code: 'register.success')}"
		redirect(controller:"authentification", action: "login")
	}

	def remindPassword() {}

	@Transactional
	def sendPasswordReset() {
		User user = User.findByUsernameOrEmail(params.username, params.email.toLowerCase())
		if (!user) {
			flash.message = "${message(code: 'remindPassword.userNotFound')}"
			return redirect(action: "remindPassword")
		}
		user.passwordResetToken = UUID.randomUUID().toString()
		user.passwordResetExpiration = new Date() + 1
		if (!user.save()) {
			flash.message = message(code: 'fx.flash.passwordTokenError', args: [user.errors])
			return redirect(action: "remindPassword")
		}
		def body = 'Hi ' + user + ', for reset your password please follow that <a href="' +
					grailsApplication.config.grails.serverURL + '/player/resetPassword?id=' + user.id +
					'&token=' + user.passwordResetToken + '">link</a>.'
		mailerService.mail(user.email, "Scatterbrain !!", body)
//		sendMail {
//			to user.email
//			subject "[FlexyGames] Scatterbrain !!"
//			html body
//		}
		flash.message = "${message(code: 'remindPassword.success')}"
		redirect(controller:"site", action: "home")
	}

	def resetPassword() {}

	@Transactional
	def refreshPassword() {
		User user = User.findByIdAndPasswordResetToken(params.id, params.token)
		if (!user) {
			flash.message = "${message(code: 'resetPassword.userNotFound')}"
			return redirect(action: "resetPassword")
		}
		if (user.passwordResetExpiration.before(new Date())) {
			flash.message = "${message(code: 'resetPassword.expiredToken')}"
			return redirect(action: "resetPassword")
		}
		user.passwordHash = new Sha512Hash(params.newPassword).toHex()
		user.passwordResetToken = "Reset already done"
		user.passwordResetExpiration = new Date()
		if (!user.save()) {
			flash.message = message(code: 'fx.flash.newPasswordError', args: [user.errors])
			return redirect(action: "resetPassword")
		}
		flash.message = "${message(code: 'resetPassword.success')}"
		redirect(controller:"site", action: "home")
	}
	
	def cal() {
		def player = User.get(params.id)
		if (!player) {
			flash.message = "${message(code: 'default.not.found.message', args: [message(code: 'player.label', default: 'Player'), params.id])}"
			return redirect(action: "list")
		}
		if (player.calendarToken != params.token) {
			flash.message = message(code: 'fx.flash.calendarLinkInvalid', args: [player])
			return redirect(action: "show", id: player.id)
		}
		String calendar = calendarService.getPlayerCalendar(player)
		// TODO mettre un bon filename dans la réponse
		response.addHeader("content-disposition", String.format("attachment;filename=%s", "FlexyCalendarFor"+player.username + ".ics"))
		log.info "Calendar generated for $player"
		render(text: calendar, contentType: 'text/calendar', encoding: 'UTF-8')
	}
}
