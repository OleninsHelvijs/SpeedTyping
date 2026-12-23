import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Checks the game rules and the drawing code without opening any windows. Run: java -ea -cp out:test-out GameStateTest */
public class GameStateTest {
	private static int checks;

	public static void main(String[] args) throws Exception {
		newGameUnlocksOnlyLevel1();
		completingALevelUnlocksTheNext();
		replayingALevelKeepsOnlyTheBest();
		beginnerNeverLosesLives();
		losingAllLivesRestartsTheWorldAndYouCanUnlockAgain();
		gameOverKeepsEarlierWorlds();
		advancedGivesALifeBackForNewLevelsOnly();
		expertNeverGivesLivesBack();
		lockedLevelCannotBeCompleted();
		progressIsSavedAndLoaded();
		brokenSaveFileStartsANewGame();
		levelDefinitionsAreComplete();
		randomKeysFollowTheLevelRules();
		everyThemeDraws();
		everyThemeSounds();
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
		check(s.totalScore() == 0 && s.totalStars() == 0, "score and stars start at 0");
		check(s.getDifficulty() == Difficulty.BEGINNER, "default difficulty is Beginner");
		check(s.isFullscreen(), "the game starts in full screen");
		check(s.isSoundOn() && s.getVolume() == 6, "sound is on at volume 6");
		s.setVolume(99);
		check(s.getVolume() == GameState.MAX_VOLUME, "volume stops at the maximum");
		s.setVolume(-3);
		check(s.getVolume() == 0, "volume stops at 0");
		check(GameState.LEVEL_COUNT == 100, "there are 100 levels");
	}

	static void completingALevelUnlocksTheNext() {
		GameState s = new GameState();
		s.completeLevel(1, 10, 3);
		check(s.isUnlocked(2), "finishing level 1 unlocks level 2");
		check(!s.isUnlocked(3), "level 3 stays locked");
		check(s.totalScore() == 10 && s.totalStars() == 3, "score is 10 with 3 stars");
		check(s.nextLevel() == 2, "level 2 is next");
	}

	static void replayingALevelKeepsOnlyTheBest() { // issue #13
		GameState s = new GameState();
		s.completeLevel(1, 8, 2);
		s.completeLevel(1, 8, 2);
		check(s.totalScore() == 8, "replaying with the same score adds nothing");
		s.completeLevel(1, 5, 1);
		check(s.totalScore() == 8 && s.bestStars(1) == 2, "a worse replay keeps the best score and stars");
		s.completeLevel(1, 10, 3);
		check(s.totalScore() == 10 && s.bestStars(1) == 3, "a better replay raises the score and stars");
		check(s.getLevelsPassed() == 1, "replaying does not unlock extra levels");
	}

	static void beginnerNeverLosesLives() {
		GameState s = new GameState();
		for (int i = 0; i < 10; i++) {
			check(!s.loseLife(), "Beginner never ends the game");
		}
		check(s.getLives() == GameState.MAX_LIVES, "Beginner keeps all lives");
	}

	static void losingAllLivesRestartsTheWorldAndYouCanUnlockAgain() { // issue #14
		GameState s = new GameState();
		s.setDifficulty(Difficulty.ADVANCED);
		s.completeLevel(1, 10, 3);
		s.completeLevel(2, 10, 3);
		s.completeLevel(3, 10, 3);
		check(GameState.MAX_LIVES == 5, "the game has 5 lives");
		for (int i = 1; i < GameState.MAX_LIVES; i++) {
			check(!s.loseLife(), "mistake " + i + " is not game over");
		}
		check(s.loseLife(), "losing the last life is game over");
		check(s.getLevelsPassed() == 0 && !s.isUnlocked(2), "the levels of world 1 are locked again");
		check(s.totalScore() == 0, "score is reset");
		check(s.getLives() == GameState.MAX_LIVES, "lives are refilled");
		s.completeLevel(1, 10, 3);
		check(s.isUnlocked(2), "level 2 unlocks again after a reset");
		s.completeLevel(2, 10, 3);
		check(s.isUnlocked(3), "level 3 unlocks again after a reset");
	}

	static void gameOverKeepsEarlierWorlds() {
		GameState s = new GameState();
		for (int level = 1; level <= 13; level++) {
			s.completeLevel(level, 10, 2);
		}
		s.setDifficulty(Difficulty.EXPERT);
		for (int i = 0; i < GameState.MAX_LIVES; i++) {
			s.loseLife();
		}
		check(s.getLevelsPassed() == 10, "game over in world 2 goes back to its first level, was " + s.getLevelsPassed());
		check(s.isCompleted(10) && s.isUnlocked(11) && !s.isUnlocked(12), "world 1 stays done, world 2 restarts");
		check(s.totalScore() == 100 && s.totalStars() == 20, "only world 2's scores are cleared");
	}

	static void advancedGivesALifeBackForNewLevelsOnly() {
		GameState s = new GameState();
		s.setDifficulty(Difficulty.ADVANCED);
		s.loseLife();
		check(s.getLives() == GameState.MAX_LIVES - 1, "mistake costs a life");
		s.completeLevel(1, 10, 3);
		check(s.getLives() == GameState.MAX_LIVES, "a new level gives a life back");
		s.loseLife();
		s.completeLevel(1, 10, 3);
		check(s.getLives() == GameState.MAX_LIVES - 1, "replaying a level gives no life back");
		s.completeLevel(2, 10, 3);
		s.completeLevel(3, 10, 3);
		check(s.getLives() == GameState.MAX_LIVES, "lives never go above the maximum");
	}

	static void expertNeverGivesLivesBack() {
		GameState s = new GameState();
		s.setDifficulty(Difficulty.EXPERT);
		s.loseLife();
		s.completeLevel(1, 10, 3);
		check(s.getLives() == GameState.MAX_LIVES - 1, "Expert gives no lives back");
		check(Difficulty.EXPERT.timed && !Difficulty.ADVANCED.timed, "only Expert has a timer");
		check(LevelDefinition.get(1).expertSeconds == 30, "level 1 has 30 seconds on Expert");
	}

	static void lockedLevelCannotBeCompleted() {
		GameState s = new GameState();
		try {
			s.completeLevel(3, 10, 3);
			check(false, "completing a locked level should fail");
		} catch (IllegalArgumentException expected) {
			check(true, "locked level rejected");
		}
	}

	static void progressIsSavedAndLoaded() throws Exception {
		Path file = Files.createTempFile("speedtyping", ".properties");
		Files.delete(file);
		GameState s = GameState.load(file);
		s.setDifficulty(Difficulty.ADVANCED);
		s.setFullscreen(false);
		s.setSoundOn(false);
		s.setVolume(3);
		s.completeLevel(1, 9, 2);
		s.completeLevel(2, 7, 3);
		s.loseLife();
		check(Files.isRegularFile(file), "progress is saved straight away");

		GameState loaded = GameState.load(file);
		check(loaded.getDifficulty() == Difficulty.ADVANCED, "difficulty is loaded");
		check(!loaded.isFullscreen(), "window mode is loaded");
		check(!loaded.isSoundOn() && loaded.getVolume() == 3, "sound settings are loaded");
		check(loaded.getLevelsPassed() == 2 && loaded.isUnlocked(3), "unlocked levels are loaded");
		check(loaded.bestScore(1) == 9 && loaded.bestScore(2) == 7, "scores are loaded");
		check(loaded.bestStars(1) == 2 && loaded.bestStars(2) == 3, "stars are loaded");
		check(loaded.getLives() == s.getLives(), "lives are loaded");
		Files.delete(file);

		GameState fresh = GameState.load(file);
		check(fresh.getDifficulty() == Difficulty.BEGINNER && fresh.getLevelsPassed() == 0,
				"a missing save file starts a new game");
	}

	static void brokenSaveFileStartsANewGame() throws Exception {
		Path file = Files.createTempFile("speedtyping", ".properties");
		Files.write(file, "levelsPassed=banana\nlives=-4\nstars=9x\ndifficulty=IMPOSSIBLE\n".getBytes("UTF-8"));
		GameState s = GameState.load(file);
		check(s.getLevelsPassed() == 0, "a broken number is ignored");
		check(s.getLives() >= 1 && s.getLives() <= GameState.MAX_LIVES, "lives stay in range");
		check(s.getDifficulty() == Difficulty.BEGINNER, "an unknown difficulty is ignored");
		Files.delete(file);
	}

	static void levelDefinitionsAreComplete() {
		check(LevelDefinition.all().size() == GameState.LEVEL_COUNT, "there is a definition for every level");
		Set<Theme> themes = new HashSet<>();
		for (int i = 0; i < LevelDefinition.all().size(); i++) {
			LevelDefinition level = LevelDefinition.all().get(i);
			check(level.number == i + 1, "levels are numbered in order");
			check(level.world == GameState.worldOf(level.number), "level " + level.number + " is in the right world");
			check(level.keyCount == 9 + level.stage, "each level in a world is one character longer");
			check(level.expertSeconds >= level.keyCount * 2, "level " + level.number + " gives at least 2 s a key");
			themes.add(level.theme);
		}
		check(themes.size() == GameState.WORLDS, "every world has its own look");
		check(LevelDefinition.get(1).focus.equals("asdfghjkl"), "world 1 is the home row");
		check(LevelDefinition.get(100).focus.contains("A") && LevelDefinition.get(100).focus.contains("!")
				&& LevelDefinition.get(100).focus.contains("7"), "world 10 mixes capitals, symbols and numbers");
		check(LevelDefinition.needsShift('A') && LevelDefinition.needsShift('?') && !LevelDefinition.needsShift('a'),
				"Shift hints are right");
	}

	static void randomKeysFollowTheLevelRules() {
		Random random = new Random(42);
		for (LevelDefinition level : LevelDefinition.all()) {
			Set<String> differentAttempts = new HashSet<>();
			for (int attempt = 0; attempt < 60; attempt++) {
				List<Character> keys = level.generateKeys(random);
				differentAttempts.add(keys.toString());
				check(keys.size() == level.keyCount, "level " + level.number + " has " + level.keyCount + " keys");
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
				check(focusKeys >= level.focusKeys(), "level " + level.number + " practises mostly its own keys");
			}
			check(differentAttempts.size() > 50, "level " + level.number + " gives different keys each time");
		}
	}

	/** Makes 20 seconds of every world's sound: it must be audible, quiet enough for a background, and never clip. */
	static void everyThemeSounds() {
		float[] buffer = new float[Ambience.SAMPLE_RATE];
		for (Theme theme : Theme.values()) {
			Ambience ambience = new Ambience(theme, 3);
			double sum = 0;
			double peak = 0;
			int count = 0;
			for (int second = 0; second < 20; second++) {
				ambience.render(buffer, buffer.length);
				for (float x : buffer) {
					check(!Float.isNaN(x), theme + " sound is a number");
					sum += x * x;
					peak = Math.max(peak, Math.abs(x));
					count++;
				}
			}
			double rms = Math.sqrt(sum / count);
			check(rms > 0.015 && rms < 0.2, theme + " sound level is " + rms);
			check(peak < 0.9, theme + " sound never clips, peak " + peak);
		}
	}

	/** Draws every theme's scenery and the runner, so a drawing bug fails here and not on someone's screen. */
	static void everyThemeDraws() {
		BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
		for (Theme theme : Theme.values()) {
			Graphics2D g = image.createGraphics();
			new Scenery(theme, 1).draw(g, 1280, 720, 504, 12345, 7.5);
			new Scenery(theme, 2).draw(g, 3000, 720, 504, -9999, 0);
			Stickman.draw(g, 300, 504, 1.4, 2.0, 10, 0.3, theme.dark);
			Draw.heart(g, 50, 50, 30, true);
			Draw.star(g, 100, 50, 20, false);
			Draw.lock(g, 150, 50, 24, Color.WHITE);
			g.dispose();
			check(image.getRGB(640, 10) != image.getRGB(640, 700), theme + " draws a sky and a ground");
		}
	}
}
