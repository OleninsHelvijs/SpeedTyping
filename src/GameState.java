import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Properties;

/**
 * Everything the game remembers: difficulty, lives, unlocked levels, scores, stars and the display
 * mode. The rules live here, with no drawing code, so they can be tested on their own.
 *
 * Progress is saved to a file in the user's home folder after every change, so closing the game
 * never loses it. A state created with new GameState() saves nothing (used by the tests).
 */
class GameState {
	static final int WORLDS = 10;
	static final int LEVELS_PER_WORLD = 10;
	static final int LEVEL_COUNT = WORLDS * LEVELS_PER_WORLD;
	static final int MAX_LIVES = 5;
	static final int MAX_STARS = 3;
	static final int MAX_VOLUME = 10;

	private Difficulty difficulty = Difficulty.BEGINNER;
	private int lives = MAX_LIVES;
	private int levelsPassed;
	/** Best score on each level. The total score is their sum, so replaying a level never counts twice. */
	private final int[] bestScores = new int[LEVEL_COUNT];
	private final int[] bestStars = new int[LEVEL_COUNT];
	private boolean fullscreen = true;
	private boolean soundOn = true;
	private int volume = 6;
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

	/** Locks every level again and starts over with a full set of lives. */
	void resetProgress() {
		levelsPassed = 0;
		Arrays.fill(bestScores, 0);
		Arrays.fill(bestStars, 0);
		lives = MAX_LIVES;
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
