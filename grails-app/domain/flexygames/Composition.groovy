package flexygames

class Composition implements Comparable<Composition> {

	String description
	Date lastUpdate
	User lastUpdater
	List<CompositionItem> items
	/** Pitch of the line-up: 1 for the players accepted on the main pitch, 2 for the ones accepted on the 2nd pitch (Accepté (2e terrain)). */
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
		description nullable: true, blank: true
		lastUpdate nullable: false
		lastUpdater nullable: false
		field nullable: true, inList: [1, 2]
		playersPerTeam nullable: true, range: 4..11
		teamAName nullable: true, blank: true, maxSize: 40
		teamBName nullable: true, blank: true, maxSize: 40
		singleTeam nullable: true
	}

	static belongsTo = [session: Session]

	static hasMany = [items: CompositionItem]

	@Override
	int compareTo(Composition o) {
		if (o != null && description != null && o.description != null) {
			def i = description.compareTo(o.description)
			if (i != 0) {
				return i
			} else {
				return -lastUpdate.compareTo(o.lastUpdate)
			}
		} else {
			return -1
		}
	}
}
