package flexygames

class Participation implements Comparable<Participation> {

	String statusCode
	String userLog
	Date lastUpdate
	String lastUpdater
	User invitedBy // for a guest account: the player who brought him to this session
	String guestName // for a guest account: the first name typed by that player ("Romain"), optional

	static final GUEST_NAME_MAX_SIZE = 30

	static final USER_LOG_MAX_SIZE = 256

	public enum Status {
		REQUESTED ("REQUESTED", "#9aa3b2"),
		AVAILABLE("AVAILABLE", "#1a9ad6"),
		DECLINED("DECLINED", "#d9475d"),
		APPROVED("APPROVED", "#34a853"),
		APPROVED_EXTRA("APPROVED_EXTRA", "#0f9b8e"),
		WAITING_LIST("WAITING_LIST", "#4b63d4"),
		REMOVED("REMOVED", "#e0861b"),
		DONE_GOOD("DONE_GOOD", "#16672f"),
		DONE_LATE("DONE_LATE", "#b3a500"),
		DONE_BAD("DONE_BAD", "#c2410c"),
		UNDONE("UNDONE", "#9b1c1c"),
		public final String code
		public final String color
		Status (String code, String color) {
			this.code = code
			this.color = color
		}
		String code() {
			return code
		}
		String color() {
			return color
		}
		static String color(String code) {
			for (Status it : Status.values()) {
				if (it.code() == code) return it.color
			}
		}
	}

	///////////////////////////////////////////////////////////////////////////
	// Grails stuff
	///////////////////////////////////////////////////////////////////////////
	
	static belongsTo = [player: User, session: Session]

	static transients = ['effective', 'approved', 'available', 'wins', 'defeats', 'draws', 'votingScore', 'actionScore']

	/** Present, late or gatecrash: the player took part. */
	static final List<String> EFFECTIVE_CODES = [
			Status.DONE_GOOD.code, Status.DONE_LATE.code, Status.DONE_BAD.code
	].asImmutable()

	static constraints = {
		player(unique:'session')
		session()
		statusCode(inList: Status.values().collect{it.code()})
		userLog(nullable: true, blank: true, maxSize: USER_LOG_MAX_SIZE)
		lastUpdate(nullable: true)
		lastUpdater(nullable: true, blank:false)
		invitedBy(nullable: true)
		guestName(nullable: true, blank: false, maxSize: GUEST_NAME_MAX_SIZE)
	}

	static mapping = {
		//cache true
		player fetch: 'join'
		session fetch: 'join'
	}
	
	///////////////////////////////////////////////////////////////////////////
	// Business methods
	///////////////////////////////////////////////////////////////////////////
	
	boolean isEffective() {
		return statusCode in EFFECTIVE_CODES
	}

	boolean isApproved() {
		return isApproved(true)
	}

	boolean isApproved(boolean withExtraField) {
		return isEffective() ||
				statusCode == Status.APPROVED.code ||
				(withExtraField && statusCode == Status.APPROVED_EXTRA.code)
	}

	boolean isAvailable() {
		return isApproved() ||
				statusCode == Status.AVAILABLE.code ||
				statusCode == Status.WAITING_LIST.code
	}

	String playerName() {
		return guestName ?: player.toString()
	}

	List<SessionRound> getWins() {
		def result = []
		for (SessionRound round : session.rounds) {
			def winningTeam
			if (round.playersForTeamA.contains(player)) {
				winningTeam = SessionRound.Result.WON_BY_TEAM_A
			} else if (round.playersForTeamB.contains(player)) {
				winningTeam = SessionRound.Result.WON_BY_TEAM_B
			}
			if (winningTeam) {
				def r = round.getResult()
				if (r == winningTeam) {
					 result << round
				}
			}
		}
		return result
	}
	
	List<SessionRound> getDefeats() {
		def result = []
		for (SessionRound round : session.rounds) {
			def winningTeam
			if (round.playersForTeamA.contains(player)) {
				winningTeam = SessionRound.Result.WON_BY_TEAM_B
			} else if (round.playersForTeamB.contains(player)) {
				winningTeam = SessionRound.Result.WON_BY_TEAM_A
			}
			if (winningTeam) {
				def r = round.getResult()
				if (r == winningTeam) {
					 result << round
				}
			}
		}
		return result
	}
	
	List<SessionRound> getDraws() {
		def result = []
		for (SessionRound round : session.rounds) {
			def r = round.getResult()
			if (round.playersForTeamA.contains(player) || round.playersForTeamB.contains(player)) {
				if (r == SessionRound.Result.DRAW) {
					 result << round
				}
			}
		}
		return result
	}
	
	// Score depending win/defeat (useless)
	def getResultScore() {
		int score = 0
		for (SessionRound round : session.rounds) {
			def winningTeam
			if (round.playersForTeamA.contains(player)) {
				winningTeam = SessionRound.Result.WON_BY_TEAM_A
			} else if (round.playersForTeamB.contains(player)) {
				winningTeam = SessionRound.Result.WON_BY_TEAM_B
			}
			if (winningTeam ) {
				def r = round.getResult()
				if (r == winningTeam) {
					 score += 1
				} /*else {
					// gestion des matchs nuls
					if (r == SessionRound.Result.DRAW) {
						score += 1
					}
				}*/
			}
		}
		return score
	}

	// Score depending action number
	def getActionScore() {
		int score = 0
		session.rounds.each{ round ->
			def actions = GameAction.findAllBySessionRoundAndMainContributor(round, this.player)
			actions.each{score++}
		}
		return score
	}
	
	// Score depending votes
	def getVotingScore() {
		int score = 0
		def votes = Vote.findAllBySessionAndPlayer(this.session, this.player)
		votes.each { vote ->
			score += vote.score
		}
		return score
	}
	
	static int getAllEffectiveCount () {
		def q = Participation.where {
			statusCode in EFFECTIVE_CODES
		}
		return q.count()
	}
	
	///////////////////////////////////////////////////////////////////////////
	// System methods
	///////////////////////////////////////////////////////////////////////////
	
	String toString() {
		return "Participation of $player for $session"
}

	public boolean equals (Object o) {
		if (o instanceof Participation) {
			return session == o.session && player == o.player && statusCode == o.statusCode && userLog == o.userLog
		}
		return false
	}

	int compareTo(Participation o) {
		int i = statusCode.compareTo(o.statusCode)
		if (i != 0) {
			return i
		}
		if (statusCode == Status.AVAILABLE.code()) {
			i = lastUpdate.compareTo(o.lastUpdate)
			if (i != 0) return i
		}
		i = player.compareTo(o.player)
		if (i != 0) {
			return i
		}
		return lastUpdate.compareTo(o.lastUpdate)
	}
}