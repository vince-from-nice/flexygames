package flexygames

import grails.gorm.transactions.Transactional
import grails.util.Holders

import java.util.regex.Matcher
import java.util.regex.Pattern

import jakarta.servlet.http.HttpSessionBindingEvent
import jakarta.servlet.http.HttpSessionBindingListener

class User implements Comparable<User>, HttpSessionBindingListener {

	//def authService

    String username
    String passwordHash
    String firstName
    String lastName
    String email
    String phoneNumber
    String company
	String city
    Integer yearBirthDate
	Date registrationDate
	String avatarName = 'no-avatar.jpg'
	String passwordResetToken
	Date passwordResetExpiration
	Date lastLogin
	Date lastLogout
	String calendarToken
	Integer participationCounter = 0
	Integer absenceCounter = 0
	Integer delayCounter = 0
	Integer gateCrashCounter = 0
	Integer waitingListCounter = 0
	Integer actionCounter = 0
	Integer voteCounter = 0
	Integer votingScoreCounter = 0
	Integer commentCounter = 0
	Date absenceLastDate
	Date delayLastDate
	Date gateCrashLastDate
	Date waitingListLastDate

	// One of the shared guest accounts (usernames Guest01 to Guest05), picked by a player who brings a friend without an
	// account: no login, no email (an address under guest.invalid that is never mailed). Who brought him is on the participation.
	Boolean guest = false
	static final String GUEST_EMAIL_DOMAIN = '@guest.invalid'
	static final int GUEST_POOL_SIZE = 5

	int scoreInCurrentSession // transient
	Membership membershipInCurrentSession // transient
	SortedSet<Team> teamsInCurrentSession = new TreeSet<Team>() // transient

	SortedSet<Role> roles
	Set<Membership> memberships // Set instead of SortedSet to avoid a NPE on ManagerController.removeMembership()
    SortedSet<GameSkill> skills
	SortedSet<Participation> participations
	Set<GameAction> actions
	Set<Vote> votes
	Set<Vote> receivedVotes

	///////////////////////////////////////////////////////////////////////////
	// Grails stuff
	///////////////////////////////////////////////////////////////////////////

    // TODO clarify many-to-many associations with Team and Session
    //static belongsTo = Team
	
    static hasMany = [roles: Role, permissions: String, memberships: Membership, 
		skills: GameSkill, participations: Participation, actions: GameAction, votes: Vote, receivedVotes: Vote]

    static mappedBy = [actions: "mainContributor", votes: "user", receivedVotes: "player", participations: "player"]

	static mapping = {
		table 'uzer'
		//cache true
		memberships lazy: true, batchSize: 50, cascade: "all-delete-orphan"
		participations lazy: true, batchSize: 50
		skills lazy: true, batchSize: 50
		actions lazy: true, batchSize: 50
		votes lazy: true, batchSize: 50
		receivedVotes lazy: true, batchSize: 50
	}

	static transients = [ 'authService', 'name',
						  'scoreInCurrentSession', 'membershipInCurrentSession', 'teamsInCurrentSession',
						  'allSubscribedTeams', 'allSubscribedSessionGroups', 'allSessions',
						  'wins', 'defeats', 'draws', 'rounds', 'votingScore', 'actionScore', 'effectiveParticipations' ]

	// Be careful with the character encoding:
	// - following line is ok in ANSI or ISO-8859
	//public static Pattern USERNAME_VALID_CHARS = Pattern.compile("[A-Za-z��������0-9_\\-]+");
	// - following line is ok in UTF-8:
	public static Pattern USERNAME_VALID_CHARS = Pattern.compile("[A-Za-zéÉèÈôÔçÇ0-9_\\-]+");

	static constraints = {
        username(nullable: false, blank: false, unique: true, minSize: 2,
			validator: {val -> Matcher m = USERNAME_VALID_CHARS.matcher(val); m.matches()})
        //passwordHash(nullable: false, blank: false)
		roles(nullable:false, minSize:1)
        firstName(nullable: true, blank: true)
        lastName(nullable: true, blank: true)
        // A guest's address is a placeholder under guest.invalid (never mailed), which the usual email check refuses
        email(nullable: false, blank: false, unique: true, validator: { val, obj ->
			(obj.guest ? val.endsWith(GUEST_EMAIL_DOMAIN) : org.apache.commons.validator.routines.EmailValidator.getInstance().isValid(val)) ?: 'email.invalid'
		})
        phoneNumber(nullable: true, blank: true)
        company(nullable: true, blank: true)
		city(nullable: true, blank: true)
        yearBirthDate(nullable: true, range:1950..2012)
        registrationDate(nullable: false)
		avatarName(nullable: true, blank: false)
        memberships(nullable: true)
        skills(nullable: true)
        participations(nullable: true)
        actions(nullable: true)
		passwordResetToken(nullable: true)
		passwordResetExpiration(nullable: true)
		lastLogin(nullable: true)
		lastLogout(nullable: true)
		calendarToken(nullable: true)
		participationCounter(nullable: true)
		absenceCounter(nullable: true)
		gateCrashCounter(nullable: true)
		waitingListCounter(nullable: true)
		delayCounter(nullable: true)
		actionCounter(nullable: true)
		voteCounter(nullable: true)
		commentCounter(nullable: true)
		absenceLastDate(nullable: true)
		delayLastDate(nullable: true)
		gateCrashLastDate(nullable: true)
		waitingListLastDate(nullable: true)
		votingScoreCounter(nullable: true)
		guest(nullable: true)
    }

	///////////////////////////////////////////////////////////////////////////
	// Business methods
	///////////////////////////////////////////////////////////////////////////

	def getName() {
		return (firstName?firstName + " ":"") + (lastName?lastName + " ":"") + "[" + username + "]"
	}

	def getSortedMemberships = {
		return memberships.sort{it.team.name}
	}

	def getEffectiveParticipations = {
		return participations.grep{it.isEffective()}
	}

	def getAllEffectiveSessions = {
		return getEffectiveParticipations()*.session
	}

	// Calculate all session groups the player has participated to (not only the groups of the team he has subscribed to)
	def getAllEffectiveSessionGroups = {
		SortedSet<SessionGroup> allSessionGroups = new TreeSet<>()
		getAllEffectiveSessions().each{allSessionGroups << it.group}
		return allSessionGroups
	}

	def getAllSubscribedTeams() {
		return memberships*.team
	}

	// TODO redo with one big request
	SortedSet<SessionGroup> getAllSubscribedSessionGroups() {
		SortedSet<SessionGroup> result = new TreeSet<SessionGroup>()
		// ERROR spi.SqlExceptionHelper  - Not specified value for parameter 1
//		def teams = getAllSubscribedTeams()
//		SortedSet<SessionGroup> result = SessionGroup.findAllByDefaultTeamsInList(teams)
		def teams = getAllSubscribedTeams()
		teams.each { team ->
			team.sessionGroups.each { group ->
				result << group
			}
		}
		return result
	}

	// TODO redo with one big request
	List<SessionGroup> getAllSubscribedSessions(Date start, Date end) {
		def result = []
		getAllSubscribedSessionGroups().each { group ->
			group.sessions.each {
				if ((start == null || it.date > start ) && (end == null || it.date < end )) {
					result << it
				}
			}
		}
		result = result.sort{ it.date }
		return result
	}

	boolean isManagedBy(String username) {
		boolean result = false
		if (!username) return false
		User user = User.findByUsername(username)
		allSubscribedTeams.each { team ->
			if (team.managers.contains(user)) result = true
		}
		return result
	}
	
	boolean isWatchingSession(Session s) {
		return SessionWatcher.findByUserAndSession(this, s) != null
	}

	List<Participation> getParticipationsVisibleInCalendar() {
		def result = []
		long now = System.currentTimeMillis()
		participations.each { p ->
			// sessions in the past 
			if (p.session.date.time < now) {
				if (p.isEffective()) {
					result << p
				}
			}
			// sessions in the future 
			else {
				if (p.statusCode == Participation.Status.REQUESTED.code() || p.statusCode == Participation.Status.AVAILABLE.code() ||
					p.statusCode == Participation.Status.APPROVED.code() || p.statusCode == Participation.Status.APPROVED_EXTRA.code() ||
						p.statusCode == Participation.Status.WAITING_LIST.code()) {
					result << p
				}
			}
		}
		return result
	}

	///////////////////////////////////////////////////////////////////////////
	// Stats methods (need to move them to UserStatsService)
	///////////////////////////////////////////////////////////////////////////

	def countRequestedCarpools() {
		return CarpoolRequest.countByEnquirer(this)
	}

	def countApprovedCarpools() {
		def q = CarpoolRequest.where {driver.driver == this}
		return q.count()
	}

	def getActionsBySessionRound(SessionRound sr) {
		def result = []
		actions.each{ action ->
			if (action.sessionRound.id == sr.id) {
				result << action
			}
		}
		return result
	}

	def getActionsBySessionGroup(SessionGroup group) {
		def result = []
		actions.each{ action ->
			if (group.id in action.sessionRound.session.group.id) {
				result << action
			}
		}
		return result
	}
	
	def getActionsByTeam(Team team) {
		def result = []
		actions.each{ action ->
			if (team.id in action.sessionRound.session.group.defaultTeams*.id) {
				result << action
			}
		}
		return result
	}
	
	int countAllActiveParticipations() {
		return Participation.countByPlayerAndStatusCodeNotEqual(this, Participation.Status.REQUESTED.code())
	}
	
	List<Participation> getActiveParticipations(params) {
		return Participation.findAllByPlayerAndStatusCodeNotEqual(this, Participation.Status.REQUESTED.code(), [sort: "session.date", order:'desc', offset: params.offset, max: params.max])
	}

	List<Participation> getEffectiveParticipationsBySessionGroup(group) {
		def result = []
		getEffectiveParticipations().each { p ->
			if (group.id in p.session.group.id) {
				result << p
			}
		}
		return result
	}
	
	List<Participation> getEffectiveParticipationsByTeam(Team team) {
		def result = []
		getEffectiveParticipations().each { p ->
			if (team.id in p.session.group.defaultTeams*.id) {
				result << p
			}
		}
		return result
	}
	
	SortedSet<Participation> getParticipationsByStatus(statusCodes) {
        return participations.grep { it.statusCode in statusCodes }
    }
	
	int countParticipationsByStatus(String statusCode) {
		Participation.countByPlayerAndStatusCode(this, statusCode)
	}
	
	List<Participation> getParticipationsByStatusAndTeam(statusCodes, Team team) {
		def result = []
		def parts = getParticipationsByStatus(statusCodes)
		parts.each { p ->
			//log.debug "\t${p.session.group.defaultTeams*.id}"
			if (team.id in p.session.group.defaultTeams*.id) {
				result << p
			}
		}
		return result
	}

	List<Participation> getParticipationsByStatusAndSessionGroup(statusCodes, SessionGroup sessionGroup) {
		def result = []
		getParticipationsByStatus(statusCodes).each { p ->
			if (sessionGroup.id == p.session.group.id) {
				result << p
			}
		}
		return result
	}

	List<SessionRound> getRoundsByTeam(team) {
		def result = []
		participations.each{ p ->
			if (team.id in p.session.group.defaultTeams*.id) {
				p.session.rounds.each { r ->
					if (this in r.playersForTeamA || this in r.playersForTeamB) result << r
				}
			}
		}
		return result
	}
	
	List<SessionRound> getRoundsBySessionGroup(group) {
		def result = []
		participations.each{ p ->
			if (group.id == p.session.group.id) {
				p.session.rounds.each { r ->
					if (this in r.playersForTeamA || this in r.playersForTeamB) result << r
				}
			}
		}
		return result
	}
	
	List<SessionRound> getWins() {
		def result = []
		participations.each{ p ->
			result += p.wins
		}
		return result
	}
	
	List<SessionRound> getDraws() {
		def result = []
		participations.each{ p ->
			result += p.draws
		}
		return result
	}
	
	List<SessionRound> getDefeats() {
		def result = []
		participations.each{ p ->
			result += p.defeats
		}
		return result
	}
	
	List<SessionRound> getWinsByTeam(team) {
		def result = []
		participations.each{ p ->
			if (team.id in p.session.group.defaultTeams*.id) result += p.wins
		}
		return result
	}
	
	List<SessionRound> getDrawsByTeam(team) {
		def result = []
		participations.each{ p ->
			if (team.id in p.session.group.defaultTeams*.id) result += p.draws
		}
		return result
	}
	
	List<SessionRound> getDefeatsByTeam(team) {
		def result = []
		participations.each{ p ->
			if (team.id in p.session.group.defaultTeams*.id) result += p.defeats
		}
		return result
	}
	
	List<SessionRound> getWinsBySessionGroup(group) {
		def result = []
		participations.each{ p ->
			if (group.id == p.session.group.id) result += p.wins
		}
		return result
	}
	
	List<SessionRound> getDrawsBySessionGroup(group) {
		def result = []
		participations.each{ p ->
			if (group.id == p.session.group.id) result += p.draws
		}
		return result
	}
	
	List<SessionRound> getDefeatsBySessionGroup(group) {
		def result = []
		participations.each{ p ->
			if (group.id == p.session.group.id) result += p.defeats
		}
		return result
	}

	def getVotingScore() {
		int score = 0
		receivedVotes.each { v ->
			score += v.score
		}
		return score
	}

	def getVotingScoreByTeam(team) {
		int score = 0
		receivedVotes.each { v ->
			if (team.id in v.session.group.defaultTeams*.id) score += v.score
		}
		return score
	}
	
	def getVotingScoreBySessionGroup(group) {
		int score = 0
		receivedVotes.each { v ->
			if (group.id == v.session.group.id) score += v.score
		}
		return score
	}

	/** Registered players only, guests left out: for the players list, the statistics, the newest players. */
	static List<User> listRegistered(Map params = [:]) {
		User.where { guest == null || guest == false }.list(params)
	}

	static int countRegistered() {
		User.where { guest == null || guest == false }.count()
	}

	/** The shared guest accounts, Guest01 first */
	static List<User> listGuests() {
		User.where { guest == true }.list(sort: 'username', order: 'asc')
	}

	/**
	 * Registered players whose login, first name or last name contains every word of the query.
	 * Fewer than two characters returns nothing, so a picker can suggest matches without listing the whole site.
	 */
	static List<User> searchRegistered(String query, int max = 12) {
		String q = query?.trim()
		if (!q || q.length() < 2) return []
		if (q.length() > 40) q = q.substring(0, 40)
		List<String> terms = q.split(/\s+/).collect { it.replaceAll('[%_\\\\]', '') }.findAll { it }.take(3)
		if (!terms) return []
		User.createCriteria().list(max: max, sort: 'username', order: 'asc') {
			or {
				isNull('guest')
				eq('guest', false)
			}
			and {
				for (String term : terms) {
					String pattern = "%${term}%"
					or {
						ilike('username', pattern)
						ilike('firstName', pattern)
						ilike('lastName', pattern)
					}
				}
			}
		}
	}

	///////////////////////////////////////////////////////////////////////////
	// System methods
	///////////////////////////////////////////////////////////////////////////
	
	public boolean equals (Object o) {
		if (o instanceof User) {
			return o.getUsername() == this.getUsername()
		}
		return false
	}
	
    public int compareTo (User o) {
		return this.getUsername().toLowerCase().compareTo(o.getUsername().toLowerCase())
    }

    public String toString() {
        return getUsername()
    }

	void valueBound(HttpSessionBindingEvent event) {
		Holders.grailsApplication.mainContext.authService.logonUser(this)
	}
	
	void valueUnbound(HttpSessionBindingEvent event) {
		Holders.grailsApplication.mainContext.authService.logoutUser(this)
	}

}
