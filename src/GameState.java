import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Properties;

/**
 * Everything the game keeps track of between screens: difficulty, lives, unlocked levels and scores.
 * The game rules live here, with no Swing code, so they can be tested on their own.
 */
class GameState {
	static final int LEVEL_COUNT = 10;
	static final int MAX_LIVES = 5;
	/** Expert time limit per level, in seconds. */
	static final int EXPERT_SECONDS = 30;
	private static final String DIFFICULTY_SETTING = "difficulty";

	private Difficulty difficulty = Difficulty.BEGINNER;
	private int lives = MAX_LIVES;
	private int levelsPassed;
	/** Best score on each level. The total score is their sum, so replaying a level never counts twice. */
	private final int[] bestScores = new int[LEVEL_COUNT];

	Difficulty getDifficulty() {
		return difficulty;
	}

	/** Changing the difficulty gives you a full set of lives. */
	void setDifficulty(Difficulty newDifficulty) {
		if (newDifficulty != difficulty) {
			difficulty = newDifficulty;
			lives = MAX_LIVES;
		}
	}

	int getLives() {
		return lives;
	}

	int getLevelsPassed() {
		return levelsPassed;
	}

	boolean isUnlocked(int level) {
		return level >= 1 && level <= Math.min(levelsPassed + 1, LEVEL_COUNT);
	}

	boolean isCompleted(int level) {
		return level >= 1 && level <= levelsPassed;
	}

	int bestScore(int level) {
		return bestScores[level - 1];
	}

	int totalScore() {
		int total = 0;
		for (int best : bestScores) {
			total += best;
		}
		return total;
	}

	/** Records a finished level. The first time a level is finished, the next one unlocks. */
	void completeLevel(int level, int points) {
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
	}

	/**
	 * Takes one life away (only on difficulties that use lives).
	 *
	 * @return true if that was the last life: progress and score are reset and lives refilled.
	 */
	boolean loseLife() {
		if (!difficulty.usesLives) {
			return false;
		}
		lives--;
		if (lives > 0) {
			return false;
		}
		resetProgress();
		return true;
	}

	/** Locks every level again and starts over with a full set of lives. */
	void resetProgress() {
		levelsPassed = 0;
		Arrays.fill(bestScores, 0);
		lives = MAX_LIVES;
	}

	/** Settings are kept in the user's home folder so they survive moving or reinstalling the game. */
	static Path defaultSettingsFile() {
		return Paths.get(System.getProperty("user.home"), ".speedtyping.properties");
	}

	/** Reads the saved difficulty. A missing or unreadable file keeps the defaults. */
	void loadSettings(Path file) {
		if (!Files.isRegularFile(file)) {
			return;
		}
		Properties settings = new Properties();
		try (Reader reader = Files.newBufferedReader(file)) {
			settings.load(reader);
		} catch (IOException e) {
			return;
		}
		String saved = settings.getProperty(DIFFICULTY_SETTING, "").trim();
		for (Difficulty d : Difficulty.values()) {
			if (d.name().equalsIgnoreCase(saved)) {
				difficulty = d;
			}
		}
	}

	void saveSettings(Path file) throws IOException {
		Properties settings = new Properties();
		settings.setProperty(DIFFICULTY_SETTING, difficulty.name());
		try (Writer writer = Files.newBufferedWriter(file)) {
			settings.store(writer, "Speed Typing settings");
		}
	}
}
