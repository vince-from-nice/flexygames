package flexygames

import grails.gorm.transactions.Transactional

@Transactional
class LineupService {

	def notificationService

	/**
	 * Lines of a team from the back to the front, by number of players per team. Only the 5 against 5 has a
	 * goalkeeper; the other formats line everybody up on the field, so nobody is sent to the goal on sign-up.
	 */
	static final Map<Integer, List<Integer>> FORMATIONS = [4: [2, 2], 5: [1, 2, 2], 6: [2, 2, 2], 7: [3, 2, 2], 8: [3, 2, 3],
			9: [4, 3, 2], 10: [4, 3, 3], 11: [4, 4, 3]]

	/** Formats whose first line is a goalkeeper. */
	static final List<Integer> WITH_GOALKEEPER = [5]

	/** Placed players, bench and spots of each line-up, plus how many players each pitch may take. */
	@Transactional(readOnly = true)
	Map prepareSessionLineups(Session session) {
		Map lineups = [:]
		session.compositions?.each { Composition composition ->
			lineups[composition.id] = [placed: placedItems(composition),
									   bench : benchPlayers(composition),
									   spots : spots(composition)]
		}
		[lineups              : lineups,
		 eligibleCountByField : [1: eligiblePlayersFor(session, 1).size(),
								 2: eligiblePlayersFor(session, 2).size()]]
	}

	/** Players who may be in a line-up of the given pitch, by name. */
	@Transactional(readOnly = true)
	List<User> eligiblePlayersFor(Session session, Integer field) {
		if (!session) return []
		if ((field ?: 1) == 2) {
			List<User> extraOnly = session.approvedParticipants - session.getApprovedParticipants(false)
			return (session.effectiveParticipants + extraOnly).unique().sort { it.username.toLowerCase() }
		}
		return session.getApprovedParticipants(false).sort { it.username.toLowerCase() }
	}

	/** Players who may be in this line-up, by name. */
	@Transactional(readOnly = true)
	List<User> eligiblePlayers(Composition composition) {
		return eligiblePlayersFor(composition.session, composition.field)
	}

	/**
	 * Items still stored for this line-up. Hibernate maps the list with items_idx, so a deleted
	 * row that was not removed through the collection leaves a null in the hole.
	 */
	List<CompositionItem> presentItems(Composition composition) {
		(composition.items ?: []).findAll { it?.player }
	}

	/** Players currently drawn on the pitch: still eligible, and with a position inside the field. */
	List<CompositionItem> placedItems(Composition composition) {
		List<User> eligible = eligiblePlayers(composition)
		presentItems(composition).findAll { CompositionItem item ->
			item.player in eligible && item.x > 0 && item.x < 1000 && item.y > 0 && item.y < 1000
		}
	}

	/** Eligible players who are not currently drawn on the pitch. */
	List<User> benchPlayers(Composition composition) {
		List<User> placedPlayers = placedItems(composition)*.player
		eligiblePlayers(composition).findAll { !(it in placedPlayers) }
	}

	/** Drops every item through the collection, so items_idx stays contiguous. */
	void discardItems(Composition composition) {
		presentItems(composition).each { CompositionItem item ->
			composition.removeFromItems(item)
			item.delete()
		}
		composition.items?.removeAll { it == null }
	}

	/**
	 * Spots of the pitch for a number of players per team, in per mille of the pitch: team A plays in the
	 * bottom half towards the top, team B in the top half. Each spot is [x, y, team] with team 0 for A and 1 for B.
	 * 4 against 4 is two lines of two, the volleyball layout.
	 */
	static List<List<Integer>> spotsFor(Integer playersPerTeam) {
		List<Integer> lines = FORMATIONS[playersPerTeam]
		if (!lines) return []
		boolean goalkeeper = playersPerTeam in WITH_GOALKEEPER
		// Field lines spread from the back (870 per mille, or 790 behind a goalkeeper at 920) to 590
		int back = goalkeeper ? 790 : 870
		int fieldLines = lines.size() - (goalkeeper ? 1 : 0)
		List<List<Integer>> spots = []
		[0, 1].each { team ->
			lines.eachWithIndex { int count, int lineIndex ->
				int y
				if (goalkeeper && lineIndex == 0) {
					y = 920
				} else {
					int fieldIndex = lineIndex - (goalkeeper ? 1 : 0)
					y = fieldLines > 1 ? (int) (back - fieldIndex * (back - 590) / (fieldLines - 1)) : 700
				}
				(1..count).each { int i ->
					int x = (int) (1000 * i / (count + 1))
					spots << (team == 0 ? [x, y, 0] : [1000 - x, 1000 - y, 1])
				}
			}
		}
		return spots
	}

	/** Spots shown on the pitch. An official match only lines up team A; team B is the external opponent. */
	List<List<Integer>> spots(Composition composition) {
		List<List<Integer>> spots = spotsFor(composition.playersPerTeam)
		return composition.singleTeam ? spots.findAll { it[2] == 0 } : spots
	}

	/**
	 * Team A for a player standing at this point. An official match is always team A.
	 * With a format, the team is the one of the nearest spot; without one, the bottom half is team A.
	 */
	boolean teamAFor(Composition composition, int x, int y) {
		if (composition.singleTeam) return true
		List<List<Integer>> spots = spotsFor(composition.playersPerTeam)
		if (!spots) return y >= 500
		List<Integer> nearest = null
		long best = Long.MAX_VALUE
		spots.each { List<Integer> spot ->
			long dx = spot[0] - x
			long dy = spot[1] - y
			long distance = dx * dx + dy * dy
			if (distance < best) {
				best = distance
				nearest = spot
			}
		}
		return nearest[2] == 0
	}

	/**
	 * Puts the eligible players on the spots, alternating between the two teams; the others stay on the bench.
	 * An official match fills team A only. Used when the manager asks for it on creation; otherwise the spots start empty.
	 */
	void placeEligiblePlayers(Composition composition) {
		List<List<Integer>> spots = spotsFor(composition.playersPerTeam)
		if (!spots) return
		List<List<Integer>> teamA = spots.findAll { it[2] == 0 }
		List<List<Integer>> teamB = spots.findAll { it[2] == 1 }
		List<List<Integer>> order = []
		if (composition.singleTeam) {
			order = teamA
		} else {
			(0..<teamA.size()).each { i -> order << teamA[i]; order << teamB[i] }
		}
		eligiblePlayers(composition).eachWithIndex { User player, int i ->
			if (i < order.size()) {
				List<Integer> spot = order[i]
				composition.addToItems(new CompositionItem(player: player, x: spot[0], y: spot[1], teamA: spot[2] == 0))
			}
		}
	}

	Composition addLineup(Session session, User manager, Integer playersPerTeam, boolean singleTeam, Integer field,
						  String description, boolean autoPlace) {
		Composition composition = new Composition(session: session,
				description: description,
				lastUpdate: new Date(),
				lastUpdater: manager,
				field: field,
				playersPerTeam: playersPerTeam,
				singleTeam: singleTeam)
		if (autoPlace) placeEligiblePlayers(composition)
		session.addToCompositions(composition)
		session.save(flush: true)
		return composition
	}

	boolean updateLineup(Composition composition, User manager, String description, String teamAName, String teamBName,
						 Collection players) {
		composition.description = description
		composition.teamAName = teamAName
		composition.teamBName = teamBName
		composition.lastUpdate = new Date()
		composition.lastUpdater = manager
		discardItems(composition)
		composition.save(flush: true)
		List<User> eligible = eligiblePlayers(composition)
		players.each { player ->
			User placedPlayer = User.get(player['id'] as Long)
			if (!placedPlayer || !(placedPlayer in eligible)) return
			CompositionItem item = new CompositionItem(player: placedPlayer, composition: composition)
			item.x = Math.max(1, Math.min(999, player['x'] as int))
			item.y = Math.max(1, Math.min(999, player['y'] as int))
			item.teamA = teamAFor(composition, item.x, item.y)
			composition.addToItems(item)
		}
		if (!composition.save()) {
			return false
		}
		notificationService.notify(
				users: composition.session.approvedParticipants.findAll { it?.id != manager.id },
				url: '/session/show/' + composition.session.id + '#compo-' + composition.id,
				title: 'notification.composition.title',
				body: 'notification.composition.body',
				bodyArgs: [user: manager.username, sessionName: composition.session.toString()])
		return true
	}

	void deleteLineup(Composition composition) {
		Session session = composition.session
		session.removeFromCompositions(composition)
		composition.delete()
	}

	/** A player who is no longer accepted for a pitch leaves its line-ups. */
	void dropIneligiblePlayer(Session session, User player) {
		session.compositions?.each { Composition composition ->
			if (!(player in eligiblePlayers(composition))) {
				CompositionItem item = presentItems(composition).find { it.player == player }
				if (item) {
					composition.removeFromItems(item)
					item.delete()
				}
			}
		}
	}
}
