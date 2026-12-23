/** Trophies you can win. Shown on the Trophies screen; a banner pops up the moment you earn one. */
enum Achievement {
	FIRST_STEPS("First steps", "Finish level 1."),
	CLEAN_RUN("Clean run", "Finish a level without a single mistake."),
	WORLD_TRAVELLER("World traveller", "Finish a whole world."),
	HALFWAY("Halfway there", "Finish level 50."),
	CHAMPION("Champion", "Finish level 100."),
	FLAWLESS_WORLD("Flawless world", "Get 3 stars on every level of a world."),
	ON_FIRE("On fire", "Type 20 characters in a row without a mistake."),
	UNSTOPPABLE("Unstoppable", "Type 50 characters in a row without a mistake."),
	MACHINE("Typing machine", "Type 100 characters in a row without a mistake."),
	QUICK_FINGERS("Quick fingers", "Finish a level at 120 characters a minute."),
	LIGHTNING("Lightning", "Finish a level at 200 characters a minute."),
	ESCAPE_ARTIST("Escape artist", "Outrun a chaser on a boss level."),
	UNTOUCHABLE("Untouchable", "Outrun all 10 chasers."),
	EXPERT_ESCAPE("Expert escape", "Outrun a chaser on Expert."),
	BEAT_YOURSELF("Beat yourself", "Finish a level faster than your ghost."),
	STAR_COLLECTOR("Star collector", "Collect 100 stars."),
	ALL_THE_STARS("All the stars", "Collect all 300 stars."),
	MARATHON("Marathon", "Type 5,000 characters correctly.");

	final String title;
	final String description;

	Achievement(String title, String description) {
		this.title = title;
		this.description = description;
	}
}
