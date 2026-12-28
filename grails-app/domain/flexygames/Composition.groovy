package flexygames

import java.util.Date;
import java.util.List;
import java.util.Set;

class Composition implements Comparable<Composition> {
	
	//CompositionType type
	String description
	//Date creation
	//User creator
	Date lastUpdate
	User lastUpdater
	List<CompositionItem> items
	/** Pitch of the composition: 1 for the players accepted on the main pitch, 2 for the ones accepted on the 2nd pitch (Accepté (2e terrain)). */
	Integer field
	/** Players per team (4 for 4 against 4, up to 11), which places empty spots on the pitch; none for a free layout. */
	Integer playersPerTeam
	/** Short name of sub-team A (the bottom half). None shows the default label. */
	String teamAName
	/** Short name of sub-team B (the top half). In an official match this names the opponent, who has no player of the session. */
	String teamBName
	/**
	 * Official match: every placed player belongs to team A (the session's side) and team B stays empty.
	 * Training: the players are split between the two sub-teams. None means two sub-teams, as the older line-ups.
	 */
	Boolean singleTeam = false

    static constraints = {
		description nullable:true, blank:true
		lastUpdate nullable:false
		lastUpdater nullable:false
		field nullable: true, inList: [1, 2]
		playersPerTeam nullable: true, range: 4..11
		teamAName nullable: true, blank: true, maxSize: 40
		teamBName nullable: true, blank: true, maxSize: 40
		singleTeam nullable: true
    }

	/** Statuses of the players who may be in a composition of the given pitch: accepted ones, then the ones who came. */
	static List<String> eligibleStatusesFor(Integer field) {
		List<String> done = [Participation.Status.DONE_GOOD.code, Participation.Status.DONE_LATE.code, Participation.Status.DONE_BAD.code]
		return (field == 2 ? [Participation.Status.APPROVED_EXTRA.code] : [Participation.Status.APPROVED.code]) + done
	}

	/** Players who may be in this composition, by name. */
	List<User> getEligiblePlayers() {
		List<String> statuses = eligibleStatusesFor(field)
		return session.participations.findAll { it.statusCode in statuses }*.player.sort { it.username.toLowerCase() }
	}

	/**
	 * Items still stored for this composition. Hibernate maps the list with items_idx, so a deleted
	 * row that was not removed through the collection leaves a null in the hole.
	 */
	List<CompositionItem> presentItems() {
		(items ?: []).findAll { it?.player }
	}

	/** Players currently drawn on the pitch: still eligible, and with a position inside the field. */
	List<CompositionItem> placedItems() {
		List<User> eligible = eligiblePlayers
		presentItems().findAll { CompositionItem item ->
			item.player in eligible && item.x > 0 && item.x < 1000 && item.y > 0 && item.y < 1000
		}
	}

	/** Eligible players who are not currently drawn on the pitch. */
	List<User> benchPlayers() {
		List<User> placedPlayers = placedItems()*.player
		eligiblePlayers.findAll { !(it in placedPlayers) }
	}

	/** Drops every item through the collection, so items_idx stays contiguous. */
	void discardItems() {
		presentItems().each { CompositionItem item ->
			removeFromItems(item)
			item.delete()
		}
		items?.removeAll { it == null }
	}

	/**
	 * Lines of a team from the back to the front, by number of players per team. Only the 5 against 5 has a
	 * goalkeeper; the other formats line everybody up on the field, so nobody is sent to the goal on sign-up.
	 */
	static final Map<Integer, List<Integer>> FORMATIONS = [4: [2, 2], 5: [1, 2, 2], 6: [2, 2, 2], 7: [3, 2, 2], 8: [3, 2, 3],
			9: [4, 3, 2], 10: [4, 3, 3], 11: [4, 4, 3]]

	/** Formats whose first line is a goalkeeper. */
	static final List<Integer> WITH_GOALKEEPER = [5]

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
	List<List<Integer>> getSpots() {
		List<List<Integer>> spots = spotsFor(playersPerTeam)
		return singleTeam ? spots.findAll { it[2] == 0 } : spots
	}

	/**
	 * Team A for a player standing at this point. An official match is always team A.
	 * With a format, the team is the one of the nearest spot; without one, the bottom half is team A.
	 */
	boolean teamAFor(int x, int y) {
		if (singleTeam) return true
		List<List<Integer>> spots = spotsFor(playersPerTeam)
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
	
	static belongsTo = [session: Session]
	
	static hasMany = [items: CompositionItem]
	
	/**
	 * Puts the eligible players on the spots, alternating between the two teams; the others stay on the bench.
	 * An official match fills team A only. Used when the manager asks for it on creation; otherwise the spots start empty.
	 */
	void placeEligiblePlayers() {
		List<List<Integer>> spots = spotsFor(playersPerTeam)
		if (!spots) return
		List<List<Integer>> teamA = spots.findAll { it[2] == 0 }
		List<List<Integer>> teamB = spots.findAll { it[2] == 1 }
		List<List<Integer>> order = []
		if (singleTeam) {
			order = teamA
		} else {
			(0..<teamA.size()).each { i -> order << teamA[i]; order << teamB[i] }
		}
		getEligiblePlayers().eachWithIndex { User player, int i ->
			if (i < order.size()) {
				List<Integer> spot = order[i]
				addToItems(new CompositionItem(player: player, x: spot[0], y: spot[1], teamA: spot[2] == 0))
			}
		}
	}

	@Override
	public int compareTo(Composition o) {
		if (o != null && description != null && o.description != null) {
			def i = description.compareTo(o.description)
			if (i != 0) {
				return i
			} else {
				return - lastUpdate.compareTo(o.lastUpdate)
			}
		} else {
			return -1
		}
	}
}
