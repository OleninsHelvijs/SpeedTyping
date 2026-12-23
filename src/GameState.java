import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Everything the game remembers: difficulty, lives, unlocked levels, scores, stars, settings,
 * trophies, the outfit, your ghosts and how well you know each key. The rules live here, with no
 * drawing code, so they can be tested on their own.
 *
 * Progress is saved to a file in the user's home folder after every change (key statistics at the
 * end of each level), so closing the game never loses it. A state created with new GameState()
 * saves nothing (used by the tests).
 */
class GameState {
	static final int WORLDS = 10;
	static final int LEVELS_PER_WORLD = 10;
	static final int LEVEL_COUNT = WORLDS * LEVELS_PER_WORLD;
	static final int MAX_LIVES = 5;
	static final int MAX_STARS = 3;
	static final int MAX_VOLUME = 10;
	/** Text sizes: normal, large, extra large. */
	static final int TEXT_SIZES = 3;
	/** The stats screen charts this many of your latest runs. */
	static final int HISTORY = 60;

	private Difficulty difficulty = Difficulty.BEGINNER;
	private int lives = MAX_LIVES;
	private int levelsPassed;
	/** Best score on each level. The total score is their sum, so replaying a level never counts twice. */
	private final int[] bestScores = new int[LEVEL_COUNT];
	private final int[] bestStars = new int[LEVEL_COUNT];
	private boolean fullscreen = true;
	private boolean soundOn = true;
	private int volume = 6;
	private boolean effectsOn = true;
	private Layout layout = Layout.US;
	private boolean coachOn = true;
	private boolean ghostOn = true;
	private boolean highContrast;
	private int textSize;
	private Outfit outfit = Outfit.PLAIN.copy();
	private final Set<Achievement> achievements = EnumSet.noneOf(Achievement.class);
	private final KeyStats keyStats = new KeyStats();
	/** Your latest finished levels: {characters a minute, accuracy %}. */
	private final List<int[]> history = new ArrayList<>();
	/** For each level, the seconds at which your fastest run typed each key; null if none yet. */
	private final double[][] ghosts = new double[LEVEL_COUNT][];
	private int bestStreak;
	private int bestSpeed;
	private int levelsFinished;
	/** Right keys in a row; carries on from level to level until a mistake. Not saved. */
	private int streak;
	private Path saveFile;

	static int worldOf(int level) {
		return (level - 1) / LEVELS_PER_WORLD + 1;
	}

	static int firstLevelOf(int world) {
		return (world - 1) * LEVELS_PER_WORLD + 1;
	}

	Difficulty getDifficulty() {
		return difficulty;
	}

	/** Changing the difficulty gives you a full set of lives. */
	void setDifficulty(Difficulty newDifficulty) {
		if (newDifficulty != difficulty) {
			difficulty = newDifficulty;
			lives = MAX_LIVES;
			save();
		}
	}

	boolean isFullscreen() {
		return fullscreen;
	}

	void setFullscreen(boolean fullscreen) {
		if (this.fullscreen != fullscreen) {
			this.fullscreen = fullscreen;
			save();
		}
	}

	boolean isSoundOn() {
		return soundOn;
	}

	void setSoundOn(boolean on) {
		if (soundOn != on) {
			soundOn = on;
			save();
		}
	}

	int getVolume() {
		return volume;
	}

	/** 0 to MAX_VOLUME; values outside are clamped. */
	void setVolume(int newVolume) {
		int clamped = clamp(newVolume, 0, MAX_VOLUME);
		if (clamped != volume) {
			volume = clamped;
			save();
		}
	}

	boolean isEffectsOn() {
		return effectsOn;
	}

	void setEffectsOn(boolean on) {
		if (effectsOn != on) {
			effectsOn = on;
			save();
		}
	}

	Layout getLayout() {
		return layout;
	}

	/** Switches the keyboard layout; every level then uses that layout's keys. */
	void setLayout(Layout newLayout) {
		LevelDefinition.useLayout(newLayout);
		if (layout != newLayout) {
			layout = newLayout;
			save();
		}
	}

	boolean isCoachOn() {
		return coachOn;
	}

	void setCoachOn(boolean on) {
		if (coachOn != on) {
			coachOn = on;
			save();
		}
	}

	boolean isGhostOn() {
		return ghostOn;
	}

	void setGhostOn(boolean on) {
		if (ghostOn != on) {
			ghostOn = on;
			save();
		}
	}

	boolean isHighContrast() {
		return highContrast;
	}

	void setHighContrast(boolean on) {
		if (highContrast != on) {
			highContrast = on;
			save();
		}
	}

	/** 0 normal, 1 large, 2 extra large. */
	int getTextSize() {
		return textSize;
	}

	void setTextSize(int size) {
		int clamped = clamp(size, 0, TEXT_SIZES - 1);
		if (clamped != textSize) {
			textSize = clamped;
			save();
		}
	}

	// ---- Wardrobe ------------------------------------------------------------------------------

	/** A copy of what the runner wears. */
	Outfit getOutfit() {
		return outfit.copy();
	}

	boolean isUnlocked(Outfit.Slot slot, int item) {
		return item >= 0 && item < slot.items.length && totalStars() >= slot.cost[item];
	}

	/** Puts an item on. Locked items are refused. */
	boolean wear(Outfit.Slot slot, int item) {
		if (!isUnlocked(slot, item)) {
			return false;
		}
		if (outfit.get(slot) != item) {
			outfit.set(slot, item);
			save();
		}
		return true;
	}

	// ---- Trophies, stats, ghosts ---------------------------------------------------------------

	boolean hasAchievement(Achievement a) {
		return achievements.contains(a);
	}

	int achievementCount() {
		return achievements.size();
	}

	/** Returns true if a was not won before. */
	boolean unlock(Achievement a) {
		if (achievements.add(a)) {
			save();
			return true;
		}
		return false;
	}

	/** Every key typed, right and wrong, for the coach and the stats screen. Saved at the end of each level. */
	KeyStats keyStats() {
		return keyStats;
	}

	int streak() {
		return streak;
	}

	/** One more right key in a row; returns the new streak. */
	int addToStreak() {
		streak++;
		bestStreak = Math.max(bestStreak, streak);
		return streak;
	}

	void breakStreak() {
		streak = 0;
	}

	int bestStreak() {
		return bestStreak;
	}

	int bestSpeed() {
		return bestSpeed;
	}

	int levelsFinished() {
		return levelsFinished;
	}

	/** Your latest runs, oldest first: {characters a minute, accuracy %}. */
	List<int[]> history() {
		return Collections.unmodifiableList(history);
	}

	/** Records a finished level for the stats screen. */
	void recordRun(int perMinute, int accuracy) {
		history.add(new int[] { Math.max(0, perMinute), clamp(accuracy, 0, 100) });
		while (history.size() > HISTORY) {
			history.remove(0);
		}
		bestSpeed = Math.max(bestSpeed, perMinute);
		levelsFinished++;
		save();
	}

	/** Seconds at which your fastest run on this level typed each key, or null. */
	double[] ghost(int level) {
		double[] g = ghosts[level - 1];
		return g == null ? null : g.clone();
	}

	/** Keeps the run as the level's ghost if it is the first or the fastest. Returns true if it was kept. */
	boolean offerGhost(int level, double[] times) {
		double[] old = ghosts[level - 1];
		if (times.length == 0 || (old != null && old.length == times.length && old[old.length - 1] <= times[times.length - 1])) {
			return false;
		}
		ghosts[level - 1] = times.clone();
		save();
		return true;
	}

	/** Saves now (key statistics are only saved when asked, not after every key). */
	void saveNow() {
		save();
	}

	int getLives() {
		return lives;
	}

	int getLevelsPassed() {
		return levelsPassed;
	}

	/** The level to play next: the first one not finished yet (or the last level). */
	int nextLevel() {
		return Math.min(levelsPassed + 1, LEVEL_COUNT);
	}

	boolean isUnlocked(int level) {
		return level >= 1 && level <= nextLevel();
	}

	boolean isCompleted(int level) {
		return level >= 1 && level <= levelsPassed;
	}

	int bestScore(int level) {
		return bestScores[level - 1];
	}

	int bestStars(int level) {
		return bestStars[level - 1];
	}

	int totalScore() {
		int total = 0;
		for (int best : bestScores) {
			total += best;
		}
		return total;
	}

	int totalStars() {
		int total = 0;
		for (int stars : bestStars) {
			total += stars;
		}
		return total;
	}

	/** Records a finished level. The first time a level is finished, the next one unlocks. */
	void completeLevel(int level, int points, int stars) {
		if (!isUnlocked(level)) {
			throw new IllegalArgumentException("Level " + level + " is locked");
		}
		if (level == levelsPassed + 1) {
			levelsPassed++;
			if (difficulty.refundsLifeOnNewLevel) {
				lives = Math.min(lives + 1, MAX_LIVES);
			}
		}
		bestScores[level - 1] = Math.max(bestScores[level - 1], points);
		bestStars[level - 1] = Math.max(bestStars[level - 1], Math.min(stars, MAX_STARS));
		save();
	}

	/**
	 * Takes one life away (only on difficulties that use lives).
	 *
	 * @return true if that was the last life: the world you are in starts over and lives are refilled.
	 */
	boolean loseLife() {
		if (!difficulty.usesLives) {
			return false;
		}
		lives--;
		if (lives > 0) {
			save();
			return false;
		}
		restartWorld();
		return true;
	}

	/** Game over: locks the levels of the current world again (earlier worlds stay done) and clears their scores. */
	private void restartWorld() {
		int first = firstLevelOf(worldOf(nextLevel()));
		for (int level = first; level < first + LEVELS_PER_WORLD; level++) {
			bestScores[level - 1] = 0;
			bestStars[level - 1] = 0;
		}
		levelsPassed = first - 1;
		lives = MAX_LIVES;
		save();
	}

	/**
	 * Locks every level again and starts over with a full set of lives. Ghosts and the outfit go too
	 * (outfits are bought with stars); trophies and key statistics stay.
	 */
	void resetProgress() {
		levelsPassed = 0;
		Arrays.fill(bestScores, 0);
		Arrays.fill(bestStars, 0);
		Arrays.fill(ghosts, null);
		outfit = Outfit.PLAIN.copy();
		lives = MAX_LIVES;
		streak = 0;
		save();
	}

	// ---- Saving --------------------------------------------------------------------------------

	static Path defaultSaveFile() {
		return Paths.get(System.getProperty("user.home"), ".speedtyping.properties");
	}

	/** Loads the saved game from file (a missing or broken file starts a new game) and saves there from now on. */
	static GameState load(Path file) {
		GameState state = new GameState();
		state.read(file);
		state.saveFile = file;
		LevelDefinition.useLayout(state.layout);
		return state;
	}

	private void read(Path file) {
		if (!Files.isRegularFile(file)) {
			return;
		}
		Properties saved = new Properties();
		try (Reader reader = Files.newBufferedReader(file)) {
			saved.load(reader);
		} catch (IOException | IllegalArgumentException e) {
			return;
		}
		String savedDifficulty = saved.getProperty("difficulty", "").trim();
		for (Difficulty d : Difficulty.values()) {
			if (d.name().equalsIgnoreCase(savedDifficulty)) {
				difficulty = d;
			}
		}
		fullscreen = !"false".equals(saved.getProperty("fullscreen", "true").trim());
		soundOn = !"false".equals(saved.getProperty("sound", "true").trim());
		volume = clamp(parse(saved.getProperty("volume"), volume), 0, MAX_VOLUME);
		lives = clamp(parse(saved.getProperty("lives"), MAX_LIVES), 1, MAX_LIVES);
		levelsPassed = clamp(parse(saved.getProperty("levelsPassed"), 0), 0, LEVEL_COUNT);
		String[] scores = saved.getProperty("scores", "").split(",");
		String stars = saved.getProperty("stars", "");
		for (int i = 0; i < levelsPassed; i++) {
			bestScores[i] = i < scores.length ? Math.max(0, parse(scores[i], 0)) : 0;
			bestStars[i] = i < stars.length() ? clamp(stars.charAt(i) - '0', 0, MAX_STARS) : 0;
		}
		effectsOn = !"false".equals(saved.getProperty("effects", "true").trim());
		String savedLayout = saved.getProperty("layout", "").trim();
		for (Layout l : Layout.values()) {
			if (l.name().equalsIgnoreCase(savedLayout)) {
				layout = l;
			}
		}
		coachOn = !"false".equals(saved.getProperty("coach", "true").trim());
		ghostOn = !"false".equals(saved.getProperty("ghost", "true").trim());
		highContrast = "true".equals(saved.getProperty("highContrast", "false").trim());
		textSize = clamp(parse(saved.getProperty("textSize"), 0), 0, TEXT_SIZES - 1);
		outfit = Outfit.decode(saved.getProperty("outfit"));
		for (String name : saved.getProperty("achievements", "").split(",")) {
			for (Achievement a : Achievement.values()) {
				if (a.name().equals(name.trim())) {
					achievements.add(a);
				}
			}
		}
		keyStats.decode(saved.getProperty("keys"));
		for (String run : saved.getProperty("history", "").split(",")) {
			String[] parts = run.split(":");
			if (parts.length == 2 && history.size() < HISTORY) {
				int perMinute = parse(parts[0], -1);
				int accuracy = parse(parts[1], -1);
				if (perMinute >= 0 && accuracy >= 0) {
					history.add(new int[] { perMinute, clamp(accuracy, 0, 100) });
				}
			}
		}
		bestStreak = Math.max(0, parse(saved.getProperty("bestStreak"), 0));
		bestSpeed = Math.max(0, parse(saved.getProperty("bestSpeed"), 0));
		levelsFinished = Math.max(0, parse(saved.getProperty("levelsFinished"), 0));
		for (int i = 0; i < LEVEL_COUNT; i++) {
			ghosts[i] = readGhost(saved.getProperty("ghost." + (i + 1)), LevelDefinition.FIRST_LEVEL_KEYS + i % LEVELS_PER_WORLD);
		}
	}

	/** A ghost is saved as hundredths of a second, one per key; anything odd is dropped. */
	private static double[] readGhost(String text, int keys) {
		if (text == null) {
			return null;
		}
		String[] parts = text.split(",");
		if (parts.length != keys) {
			return null;
		}
		double[] times = new double[keys];
		for (int k = 0; k < keys; k++) {
			int hundredths = parse(parts[k], -1);
			if (hundredths < 0 || (k > 0 && hundredths < times[k - 1] * 100 - 0.5)) {
				return null;
			}
			times[k] = hundredths / 100.0;
		}
		return times;
	}

	private void save() {
		if (saveFile == null) {
			return;
		}
		Properties saved = new Properties();
		saved.setProperty("difficulty", difficulty.name());
		saved.setProperty("fullscreen", String.valueOf(fullscreen));
		saved.setProperty("sound", String.valueOf(soundOn));
		saved.setProperty("volume", String.valueOf(volume));
		saved.setProperty("lives", String.valueOf(lives));
		saved.setProperty("levelsPassed", String.valueOf(levelsPassed));
		StringBuilder scores = new StringBuilder();
		StringBuilder stars = new StringBuilder();
		for (int i = 0; i < LEVEL_COUNT; i++) {
			scores.append(i == 0 ? "" : ",").append(bestScores[i]);
			stars.append(bestStars[i]);
		}
		saved.setProperty("scores", scores.toString());
		saved.setProperty("stars", stars.toString());
		saved.setProperty("effects", String.valueOf(effectsOn));
		saved.setProperty("layout", layout.name());
		saved.setProperty("coach", String.valueOf(coachOn));
		saved.setProperty("ghost", String.valueOf(ghostOn));
		saved.setProperty("highContrast", String.valueOf(highContrast));
		saved.setProperty("textSize", String.valueOf(textSize));
		saved.setProperty("outfit", outfit.encode());
		StringBuilder won = new StringBuilder();
		for (Achievement a : achievements) {
			won.append(won.length() == 0 ? "" : ",").append(a.name());
		}
		saved.setProperty("achievements", won.toString());
		saved.setProperty("keys", keyStats.encode());
		StringBuilder runs = new StringBuilder();
		for (int[] run : history) {
			runs.append(runs.length() == 0 ? "" : ",").append(run[0]).append(':').append(run[1]);
		}
		saved.setProperty("history", runs.toString());
		saved.setProperty("bestStreak", String.valueOf(bestStreak));
		saved.setProperty("bestSpeed", String.valueOf(bestSpeed));
		saved.setProperty("levelsFinished", String.valueOf(levelsFinished));
		for (int i = 0; i < LEVEL_COUNT; i++) {
			if (ghosts[i] != null) {
				StringBuilder ghost = new StringBuilder();
				for (double t : ghosts[i]) {
					ghost.append(ghost.length() == 0 ? "" : ",").append(Math.round(t * 100));
				}
				saved.setProperty("ghost." + (i + 1), ghost.toString());
			}
		}
		try (Writer writer = Files.newBufferedWriter(saveFile)) {
			saved.store(writer, "Speed Typing progress");
		} catch (IOException e) {
			System.err.println("Could not save progress to " + saveFile + ": " + e.getMessage());
		}
	}

	private static int parse(String text, int fallback) {
		try {
			return text == null ? fallback : Integer.parseInt(text.trim());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
