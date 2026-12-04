package flexygames

class SiteController {

	def mailerService
	
	static int STATS_TEAMS_SIZE = 10
	static int STATS_SESSIONS_GROUPS_SIZE = 10
	static int STATS_SCORERS_SIZE = 20
	
    def home = {
		def users = User.list(sort: 'registrationDate', order:'desc', max: 3)
		def sessions = Session.findAllByDateBetween(new Date() - 2, new Date() + 6, [sort: 'date', order:'asc'])
		// Next session where the current user has been accepted, shown on top of the home page
		def nextSession = null
		if (request.currentUser) {
			def acceptedCodes = [Participation.Status.APPROVED.code, Participation.Status.APPROVED_EXTRA.code]
			def next = Participation.executeQuery(
					'select p.session from Participation p where p.player = :player and p.statusCode in (:codes) and p.session.date > :now order by p.session.date asc',
					[player: request.currentUser, codes: acceptedCodes, now: new Date()], [max: 1])
			nextSession = next ? next[0] : null
		}
		render(view: 'home', model: [users: users, sessions: sessions, nextSession: nextSession])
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
	
	def stats = {
		def users = User.getAll()
		def teams = top(Team.getAll(), STATS_TEAMS_SIZE) { it.memberships.size() }
				.collect { [label: it.key.name, value: it.value, link: [controller: 'teams', action: 'show', id: it.key.id]] }
		def groups = top(SessionGroup.getAll(), STATS_SESSIONS_GROUPS_SIZE) { it.sessions.size() }
				.collect { [label: it.key.name, value: it.value, link: [controller: 'sessions', action: 'list', params: [filteredSessionGroup: it.key.id]]] }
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
