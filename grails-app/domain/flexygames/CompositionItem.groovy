package flexygames

class CompositionItem implements Comparable<CompositionItem> {

	int x
	int y
	/** True for sub-team A (bottom half, or the session's side in an official match), false for sub-team B. None on line-ups saved before sub-teams: the half of the pitch decides. */
	Boolean teamA

    static constraints = {
		teamA nullable: true
    }

	/** Team A, including older line-ups that only stored the position (the bottom half is team A). */
	boolean isOnTeamA() {
		if (teamA != null) return teamA
		return y >= 500
	}
	
	static belongsTo = [composition: Composition, player: User]

	@Override
	public int compareTo(CompositionItem o) {
		if (o != null) {
			def i = composition.compareTo(o.composition)
			if (i != 0) {
				return i
			} else {
				return - player.compareTo(o.player)
			}
		} else {
			return -1
		}
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		CompositionItem other = (CompositionItem) obj;
		if (composition != obj.composition || player != obj.player) 
			return false;
		return true;
	}
	
	
	
}
