/** The difficulty levels offered on the Options screen. */
enum Difficulty {
	BEGINNER("Beginner",
			"No lives, no timer and slow chasers on boss levels. Take as long as you need and learn the keys.",
			false, false, false, 0.6),
	ADVANCED("Advanced",
			"You have " + GameState.MAX_LIVES + " lives. Each mistake costs one, and finishing a new level gives one"
					+ " back. Lose them all and you go back to the start of the world you are in.",
			true, true, false, 0.9),
	EXPERT("Expert",
			GameState.MAX_LIVES + " lives and none given back. Every level has a timer that starts with your first"
					+ " key (boss levels have a fast chaser instead); running out of time costs a life.",
			true, false, true, 1.2);

	final String label;
	final String description;
	/** Whether mistakes cost lives. */
	final boolean usesLives;
	/** Whether finishing a level for the first time gives a life back. */
	final boolean refundsLifeOnNewLevel;
	/** Whether levels have a time limit (see LevelDefinition.expertSeconds). */
	final boolean timed;
	/** How fast the chaser on boss levels runs, compared with Advanced (see LevelDefinition.chaseKeysPerSecond). */
	final double chaseSpeed;

	Difficulty(String label, String description, boolean usesLives, boolean refundsLifeOnNewLevel, boolean timed,
			double chaseSpeed) {
		this.label = label;
		this.description = description;
		this.usesLives = usesLives;
		this.refundsLifeOnNewLevel = refundsLifeOnNewLevel;
		this.timed = timed;
		this.chaseSpeed = chaseSpeed;
	}
}
