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
	/** Players per team (5 for 5 against 5, up to 11), which places empty spots on the pitch; none for a free layout. */
	Integer playersPerTeam

    static constraints = {
		description nullable:true, blank:true
		lastUpdate nullable:false
		lastUpdater nullable:false
		field nullable: true, inList: [1, 2]
		playersPerTeam nullable: true, range: 5..11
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
	 * Lines of a team from the back to the front, by number of players per team. Only the 5 against 5 has a
	 * goalkeeper; the other formats line everybody up on the field, so nobody is sent to the goal on sign-up.
	 */
	static final Map<Integer, List<Integer>> FORMATIONS = [5: [1, 2, 2], 6: [2, 2, 2], 7: [3, 2, 2], 8: [3, 2, 3],
			9: [4, 3, 2], 10: [4, 3, 3], 11: [4, 4, 3]]

	/** Formats whose first line is a goalkeeper. */
	static final List<Integer> WITH_GOALKEEPER = [5]

	/**
	 * Spots of the pitch for a number of players per team, in per mille of the pitch: the first team plays in the
	 * bottom half towards the top, the second one in the top half. Each spot is [x, y, team].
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

	List<List<Integer>> getSpots() {
		return spotsFor(playersPerTeam)
	}
	
	static belongsTo = [session: Session]
	
	static hasMany = [items: CompositionItem]
	
	/**
	 * Puts the eligible players on the spots, alternating between the two teams; the others stay on the bench.
	 * Used when the manager asks for it on creation; otherwise the spots start empty.
	 */
	void placeEligiblePlayers() {
		List<List<Integer>> spots = getSpots()
		if (!spots) return
		List<List<Integer>> teamA = spots.findAll { it[2] == 0 }
		List<List<Integer>> teamB = spots.findAll { it[2] == 1 }
		List<List<Integer>> order = []
		(0..<teamA.size()).each { i -> order << teamA[i]; order << teamB[i] }
		getEligiblePlayers().eachWithIndex { User player, int i ->
			if (i < order.size()) addToItems(new CompositionItem(player: player, x: order[i][0], y: order[i][1]))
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
