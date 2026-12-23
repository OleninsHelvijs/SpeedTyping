/** The difficulty levels offered on the Options screen. */
enum Difficulty {
	BEGINNER("Beginner",
			"No lives and no timer. Take as long as you need and learn the keys.",
			false, false, false),
	ADVANCED("Advanced",
			"You have " + GameState.MAX_LIVES + " lives. Each mistake costs one, and finishing a new level gives one"
					+ " back. Lose them all and you go back to the start of the world you are in.",
			true, true, false),
	EXPERT("Expert",
			GameState.MAX_LIVES + " lives and none given back. Every level has a timer that starts with your first"
					+ " key; running out of time costs a life. Lose them all and the world starts over.",
			true, false, true);

	final String label;
	final String description;
	/** Whether mistakes cost lives. */
	final boolean usesLives;
	/** Whether finishing a level for the first time gives a life back. */
	final boolean refundsLifeOnNewLevel;
	/** Whether levels have a time limit (see LevelDefinition.expertSeconds). */
	final boolean timed;

	Difficulty(String label, String description, boolean usesLives, boolean refundsLifeOnNewLevel, boolean timed) {
		this.label = label;
		this.description = description;
		this.usesLives = usesLives;
		this.refundsLifeOnNewLevel = refundsLifeOnNewLevel;
		this.timed = timed;
	}
}
