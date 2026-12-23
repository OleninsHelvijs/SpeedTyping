import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Checks the game rules without opening any windows. Run: java -ea -cp out:test-out GameStateTest */
public class GameStateTest {
	private static int checks;

	public static void main(String[] args) throws Exception {
		newGameUnlocksOnlyLevel1();
		completingALevelUnlocksTheNext();
		replayingALevelKeepsOnlyTheBestScore();
		beginnerNeverLosesLives();
		losingAllLivesLocksEverythingAndYouCanUnlockAgain();
		advancedGivesALifeBackForNewLevelsOnly();
		expertNeverGivesLivesBack();
		lockedLevelCannotBeCompleted();
		settingsAreSavedAndLoaded();
		levelDefinitionsAreComplete();
		randomKeysFollowTheLevelRules();
		System.out.println("GameStateTest: all " + checks + " checks passed");
	}

	static void check(boolean condition, String message) {
		checks++;
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	static void newGameUnlocksOnlyLevel1() {
		GameState s = new GameState();
		check(s.isUnlocked(1), "level 1 is open at the start");
		check(!s.isUnlocked(2), "level 2 is locked at the start");
		check(s.totalScore() == 0, "score starts at 0");
		check(s.getDifficulty() == Difficulty.BEGINNER, "default difficulty is Beginner");
	}

	static void completingALevelUnlocksTheNext() {
		GameState s = new GameState();
		s.completeLevel(1, 10);
		check(s.isUnlocked(2), "finishing level 1 unlocks level 2");
		check(!s.isUnlocked(3), "level 3 stays locked");
		check(s.totalScore() == 10, "score is 10");
	}

	static void replayingALevelKeepsOnlyTheBestScore() { // issue #13
		GameState s = new GameState();
		s.completeLevel(1, 8);
		s.completeLevel(1, 8);
		check(s.totalScore() == 8, "replaying with the same score adds nothing");
		s.completeLevel(1, 5);
		check(s.totalScore() == 8, "a worse replay keeps the best score");
		s.completeLevel(1, 10);
		check(s.totalScore() == 10, "a better replay raises the score");
		check(s.getLevelsPassed() == 1, "replaying does not unlock extra levels");
	}

	static void beginnerNeverLosesLives() {
		GameState s = new GameState();
		for (int i = 0; i < 10; i++) {
			check(!s.loseLife(), "Beginner never ends the game");
		}
		check(s.getLives() == GameState.MAX_LIVES, "Beginner keeps all lives");
	}

	static void losingAllLivesLocksEverythingAndYouCanUnlockAgain() { // issue #14
		GameState s = new GameState();
		s.setDifficulty(Difficulty.ADVANCED);
		s.completeLevel(1, 10);
		s.completeLevel(2, 10);
		s.completeLevel(3, 10);
		check(GameState.MAX_LIVES == 5, "the game has 5 lives");
		for (int i = 1; i < GameState.MAX_LIVES; i++) {
			check(!s.loseLife(), "mistake " + i + " is not game over");
		}
		check(s.loseLife(), "losing the last life is game over");
		check(s.getLevelsPassed() == 0 && !s.isUnlocked(2), "all levels are locked again");
		check(s.totalScore() == 0, "score is reset");
		check(s.getLives() == GameState.MAX_LIVES, "lives are refilled");
		s.completeLevel(1, 10);
		check(s.isUnlocked(2), "level 2 unlocks again after a reset");
		s.completeLevel(2, 10);
		check(s.isUnlocked(3), "level 3 unlocks again after a reset");
	}

	static void advancedGivesALifeBackForNewLevelsOnly() {
		GameState s = new GameState();
		s.setDifficulty(Difficulty.ADVANCED);
		s.loseLife();
		check(s.getLives() == GameState.MAX_LIVES - 1, "mistake costs a life");
		s.completeLevel(1, 10);
		check(s.getLives() == GameState.MAX_LIVES, "a new level gives a life back");
		s.loseLife();
		s.completeLevel(1, 10);
		check(s.getLives() == GameState.MAX_LIVES - 1, "replaying a level gives no life back");
		s.completeLevel(2, 10);
		s.completeLevel(3, 10);
		check(s.getLives() == GameState.MAX_LIVES, "lives never go above the maximum");
	}

	static void expertNeverGivesLivesBack() {
		GameState s = new GameState();
		s.setDifficulty(Difficulty.EXPERT);
		s.loseLife();
		s.completeLevel(1, 10);
		check(s.getLives() == GameState.MAX_LIVES - 1, "Expert gives no lives back");
		check(Difficulty.EXPERT.secondsPerLevel == 30, "Expert has 30 seconds per level");
	}

	static void lockedLevelCannotBeCompleted() {
		GameState s = new GameState();
		try {
			s.completeLevel(3, 10);
			check(false, "completing a locked level should fail");
		} catch (IllegalArgumentException expected) {
			check(true, "locked level rejected");
		}
	}

	static void settingsAreSavedAndLoaded() throws Exception {
		Path file = Files.createTempFile("speedtyping", ".properties");
		GameState s = new GameState();
		s.setDifficulty(Difficulty.EXPERT);
		s.saveSettings(file);
		GameState loaded = new GameState();
		loaded.loadSettings(file);
		check(loaded.getDifficulty() == Difficulty.EXPERT, "saved difficulty is loaded again");
		Files.delete(file);
		GameState fresh = new GameState();
		fresh.loadSettings(file);
		check(fresh.getDifficulty() == Difficulty.BEGINNER, "a missing settings file keeps the default");
	}

	static void levelDefinitionsAreComplete() {
		check(LevelDefinition.all().size() == GameState.LEVEL_COUNT, "there is a definition for every level");
		for (int i = 0; i < LevelDefinition.all().size(); i++) {
			LevelDefinition level = LevelDefinition.all().get(i);
			check(level.number == i + 1, "levels are numbered in order");
			check(GameStateTest.class.getResource("/" + level.background) != null,
					"background " + level.background + " exists (issue #12)");
		}
		for (String picture : new String[] { "Launcher_BG.jpg", "profile_BG.jpg", "Lifes.png", "rsz_stman.png" }) {
			check(GameStateTest.class.getResource("/" + picture) != null, picture + " exists");
		}
	}

	static void randomKeysFollowTheLevelRules() {
		Random random = new Random(42);
		for (LevelDefinition level : LevelDefinition.all()) {
			Set<String> differentAttempts = new HashSet<>();
			for (int attempt = 0; attempt < 200; attempt++) {
				List<Character> keys = level.generateKeys(random);
				differentAttempts.add(keys.toString());
				check(keys.size() == LevelDefinition.KEYS_PER_LEVEL, "level " + level.number + " has 10 keys");
				int focusKeys = 0;
				for (int k = 0; k < keys.size(); k++) {
					char c = keys.get(k);
					check(c > ' ' && c < 127, "level " + level.number + " key '" + c + "' is a visible character");
					boolean inFocus = level.focus.indexOf(c) >= 0;
					check(inFocus || level.review.indexOf(c) >= 0,
							"level " + level.number + " key '" + c + "' belongs to the level");
					if (inFocus) {
						focusKeys++;
					}
					check(k == 0 || c != keys.get(k - 1), "level " + level.number + " never repeats a key twice in a row");
				}
				check(focusKeys >= LevelDefinition.FOCUS_KEYS, "level " + level.number + " practises mostly its own keys");
			}
			check(differentAttempts.size() > 150, "level " + level.number + " gives different keys each time");
		}
		check(LevelDefinition.get(1).focus.equals("asdfghjkl"), "level 1 is the home row");
		check(LevelDefinition.get(10).focus.contains("A") && LevelDefinition.get(10).focus.contains("!")
				&& LevelDefinition.get(10).focus.contains("7"), "level 10 mixes capitals, symbols and numbers");
	}
}
