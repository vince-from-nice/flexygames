package flexygames

import java.awt.List;

class SessionRound /*implements Comparable<SessionRound> */{

	SortedSet<User> playersForTeamA
	SortedSet<User> playersForTeamB
	/** Short name copied from the line-up, then editable on the scoresheet. None shows the default label. */
	String teamAName
	String teamBName

	public enum Result {
		WON_BY_TEAM_A,
		WON_BY_TEAM_B,
		DRAW
	}
	
	///////////////////////////////////////////////////////////////////////////
	// Grails stuff
	///////////////////////////////////////////////////////////////////////////
	
	static belongsTo = [session: Session]

	static hasMany = [playersForTeamA: User, playersForTeamB: User, actions: GameAction]

	static mapping = {
		actions lazy: true, batchSize: 50, cascade: "all-delete-orphan"
		playersForTeamA lazy: true, batchSize: 50
		playersForTeamB lazy: true, batchSize: 50
	}
	
	static constraints = {
		session()
		playersForTeamA(nullable: true)
		playersForTeamB(nullable: true)
		teamAName nullable: true, blank: true, maxSize: 40
		teamBName nullable: true, blank: true, maxSize: 40
	}
	
	static transients = ['result', 'playerScores']
	
	///////////////////////////////////////////////////////////////////////////
	// Business methods
	///////////////////////////////////////////////////////////////////////////

	
	def getActionsByTeam(teamA) {
		def result = []
		// add attribued actions
		def players = teamA ? playersForTeamA : playersForTeamB
		actions.each{ action -> 
			if (action.mainContributor != null && players.contains(action.mainContributor)) result << action 
		}
		// add unattribued actions
		actions.each{ action -> 
			if (action.mainContributor == null && action.forFirstTeamIfOrphelin == teamA) result << action 
		}
		return result
	}

	public Result getResult() {
		// TODO should optimize it, maybe with persistent results (ie. saved into DB)
		def scoreTeamA = getActionsByTeam(true).size()
		def scoreTeamB = getActionsByTeam(false).size()
		if (scoreTeamA > scoreTeamB) {
			return Result.WON_BY_TEAM_A
		} else if (scoreTeamA < scoreTeamB) {
			return Result.WON_BY_TEAM_B
		} else {
			return Result.DRAW
		}
	}
	
	/**
	 * Copies a line-up: placed players join their sub-team, the others stay off the sheet.
	 * An official match only fills team A. Without a line-up, everyone starts on team A.
	 */
	void fillFromLineup(Composition composition, Collection<User> players) {
		Collection<User> pool = players ?: []
		if (!composition) {
			pool.each { User player -> if (player) addToPlayersForTeamA(player) }
			return
		}
		teamAName = composition.teamAName
		teamBName = composition.teamBName
		Set<Long> allowed = pool.collect { it?.id }.findAll { it != null } as Set
		composition.items?.each { CompositionItem item ->
			User player = item?.player
			if (!player || !(player.id in allowed)) return
			if (item.x <= 0 || item.x >= 1000 || item.y <= 0 || item.y >= 1000) return
			// An official match lines up one team: the opponent side stays empty.
			if (composition.singleTeam || item.onTeamA) addToPlayersForTeamA(player)
			else addToPlayersForTeamB(player)
		}
	}

	/** Goals or points of each player, by id. Actions with no player are not included. */
	Map<Long, Integer> getPlayerScores() {
		Map<Long, Integer> scores = [:]
		actions?.each { GameAction action ->
			if (action.mainContributor?.id != null) {
				Long id = action.mainContributor.id
				scores[id] = (scores[id] ?: 0) + 1
			}
		}
		return scores
	}

	/** Goals or points of a team that are not tied to a player. */
	int unattributedFor(boolean teamA) {
		return actions?.count { it.mainContributor == null && it.forFirstTeamIfOrphelin == teamA } ?: 0
	}

	Set<GameAction> getActionsByMainContributor(User p) {
		return GameAction.findAllBySessionRoundAndMainContributor(this, p)
	}
	
	Set<GameAction> getUnattribuedActions(Boolean forFirstTeam) {
		// works only with Grails 2.0 because more than 2 args
		//return GameAction.findAllBySessionRoundAndMainContributorIsNullAndForFirstTeamIfOrphelin(this, forFirstTeam)
		def c = GameAction.createCriteria()
		return c {
			eq("sessionRound", this)
			isNull("mainContributor")
			eq("forFirstTeamIfOrphelin", forFirstTeam)
		}
	}
	
	///////////////////////////////////////////////////////////////////////////
	// System methods
	///////////////////////////////////////////////////////////////////////////
	
	//	public int compareTo (Object o) {
	//		if (o instanceof SessionRound && o.session == o.session) {
	//			return o.index.compareTo (o.index)
	//		}
	//		else return -1
	//	}
}
