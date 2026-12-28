package flexygames

import grails.gorm.transactions.Transactional

class SiteController {

	def mailerService
	
	static int STATS_TEAMS_SIZE = 20
	static int STATS_SESSIONS_GROUPS_SIZE = 20
	static int STATS_SCORERS_SIZE = 20
	
    def home = {
		def users = User.listRegistered(sort: 'registrationDate', order:'desc', max: 3)
		def sessions = Session.findAllByDateBetween(new Date() - 1, new Date() + 5, [sort: 'date', order:'asc'])
		render(view: 'home', model: [users: users, sessions: sessions])
    }
    
    def about = {
        render (view: "about")
    }
	
	def features = {
		render (view: "features")
	}
	
	def tutorial = {
		render (view: "tutorial")
	}
	
	def contact = { flexygames.command.ContactCommand cmd ->
		if (!request.post) {
			return render (view: "contact", )
		}
		if (cmd.hasErrors()) {
			//flash.message = "Unable to send message !"
			return render (view: "contact", model: [contactForm: cmd])
		}
		if (cmd.botChalenge != "21") {
			flash.error = message(code: 'fx.flash.botAnswerWrong')
			return render (view: "contact", model: [contactForm: cmd])
		}
		mailerService.mailForContact(cmd.email, cmd.subject, cmd.body)
		flash.message = message(code: 'fx.flash.messageSent')
		redirect(action: 'home')
	}
	
	/**
	 * Stores the language chosen in the header. A logged-in player is written on User,
	 * so the profile and the notifications follow. An anonymous visitor stays on the session.
	 */
	@Transactional
	def language() {
		String lang = params.lang
		if (lang in User.SUPPORTED_LANGUAGES) {
			session.language = lang
			User user = request.currentUser
			if (user) {
				user.language = lang
				user.save(flush: true)
			}
		}
		String back = request.getHeader('Referer')
		boolean sameSite = false
		if (back) {
			try {
				URI uri = new URI(back)
				sameSite = uri.host && uri.host.equalsIgnoreCase(request.serverName)
			} catch (ignored) {
			}
		}
		if (sameSite && !back.contains('/site/language')) {
			redirect(url: back)
		} else {
			redirect(action: 'home')
		}
	}

	def stats = {
		def users = User.listRegistered()
		def teams = top(Team.getAll(), STATS_TEAMS_SIZE) { it.memberships.size() }
				.collect { [label: it.key.name, value: it.value, link: [controller: 'team', action: 'show', id: it.key.id]] }
		def groups = top(SessionGroup.getAll(), STATS_SESSIONS_GROUPS_SIZE) { it.sessions.size() }
				.collect { entry ->
					Team team = entry.key.defaultTeams?.find { it }
					[label: entry.key.name, value: entry.value,
					 link: [controller: 'session', action: 'list', params: team ? [team: team.id.toString()] : [:]]]
				}
		def participants = top(users, STATS_SCORERS_SIZE) { it.participationCounter }
				.collect { [label: it.key.username, value: it.value, link: [controller: 'player', action: 'show', id: it.key.id]] }
		def posters = top(users, STATS_SCORERS_SIZE) { it.commentCounter }
				.collect { [label: it.key.username, value: it.value, link: [controller: 'player', action: 'show', id: it.key.id]] }
		render (view: "stats", model: ['teams': teams, 'groups' : groups, 'participants': participants, 'posters': posters])
	}

	/** The items with the highest positive values, highest first, as entries item -> value. */
	private static List<Map.Entry> top(Collection items, int size, Closure<Number> valueOf) {
		items.collectEntries { [(it): valueOf(it) ?: 0] }
				.findAll { it.value > 0 }
				.sort { -it.value }
				.take(size)
				.collect()
	}
}
