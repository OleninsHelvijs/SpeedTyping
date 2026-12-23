/** The difficulty levels offered on the Options screen. */
enum Difficulty {
	BEGINNER("Beginner",
			"Take as much time and as many attempts as you need to complete each level.",
			false, false, 0),
	ADVANCED("Advanced",
			"You start with " + GameState.MAX_LIVES + " lives. Each mistake takes one away, and finishing a new"
					+ " level gives one back (up to " + GameState.MAX_LIVES + "). Losing all lives locks the levels again.",
			true, true, 0),
	EXPERT("Expert",
			GameState.MAX_LIVES + " lives for the whole game and no lives given back. You have "
					+ GameState.EXPERT_SECONDS + " seconds to finish each level"
					+ " once you type the first key; running out of time costs a life.",
			true, false, GameState.EXPERT_SECONDS);

	final String label;
	final String description;
	/** Whether mistakes cost lives. */
	final boolean usesLives;
	/** Whether finishing a level for the first time gives a life back. */
	final boolean refundsLifeOnNewLevel;
	/** Time limit per level in seconds; 0 means no limit. */
	final int secondsPerLevel;

	Difficulty(String label, String description, boolean usesLives, boolean refundsLifeOnNewLevel,
			int secondsPerLevel) {
		this.label = label;
		this.description = description;
		this.usesLives = usesLives;
		this.refundsLifeOnNewLevel = refundsLifeOnNewLevel;
		this.secondsPerLevel = secondsPerLevel;
	}
}
