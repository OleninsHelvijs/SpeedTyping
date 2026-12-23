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
		layoutsAreConsistent();
		coachPicksWeakKeysMoreOften();
		keyStatsAreSavedAndRead();
		outfitsUnlockWithStars();
		ghostKeepsTheFastestRun();
		trophiesStreaksAndHistory();
		everyThemeDraws();
		everyThemeSounds();
		everyEffectSounds();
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
		s.setLayout(Layout.GERMAN);
		s.setCoachOn(false);
		s.setGhostOn(false);
		s.setHighContrast(true);
		s.setTextSize(2);
		s.setEffectsOn(false);
		s.wear(Outfit.Slot.HAT, 1);
		s.unlock(Achievement.CLEAN_RUN);
		s.keyStats().hit('q', 0.7);
		s.recordRun(140, 97);
		double[] ghost = new double[10];
		for (int i = 0; i < ghost.length; i++) {
			ghost[i] = i * 0.37;
		}
		s.offerGhost(1, ghost);
		s.saveNow();
		check(Files.isRegularFile(file), "progress is saved straight away");

		GameState loaded = GameState.load(file);
		check(loaded.getDifficulty() == Difficulty.ADVANCED, "difficulty is loaded");
		check(!loaded.isFullscreen(), "window mode is loaded");
		check(!loaded.isSoundOn() && loaded.getVolume() == 3, "sound settings are loaded");
		check(loaded.getLevelsPassed() == 2 && loaded.isUnlocked(3), "unlocked levels are loaded");
		check(loaded.bestScore(1) == 9 && loaded.bestScore(2) == 7, "scores are loaded");
		check(loaded.bestStars(1) == 2 && loaded.bestStars(2) == 3, "stars are loaded");
		check(loaded.getLives() == s.getLives(), "lives are loaded");
		check(loaded.getLayout() == Layout.GERMAN && LevelDefinition.layout() == Layout.GERMAN, "the layout is loaded");
		check(!loaded.isCoachOn() && !loaded.isGhostOn() && loaded.isHighContrast() && loaded.getTextSize() == 2
				&& !loaded.isEffectsOn(), "practice, sound and accessibility settings are loaded");
		check(loaded.getOutfit().get(Outfit.Slot.HAT) == 1, "the outfit is loaded");
		check(loaded.hasAchievement(Achievement.CLEAN_RUN), "trophies are loaded");
		check(loaded.keyStats().hits('q') == 1, "key statistics are loaded");
		check(loaded.history().size() == 1 && loaded.history().get(0)[0] == 140 && loaded.bestSpeed() == 140,
				"the speed history is loaded");
		check(loaded.ghost(1) != null && Math.abs(loaded.ghost(1)[9] - 3.33) < 0.01, "ghosts are loaded");
		LevelDefinition.useLayout(Layout.US);
		Files.delete(file);

		GameState fresh = GameState.load(file);
		check(fresh.getDifficulty() == Difficulty.BEGINNER && fresh.getLevelsPassed() == 0,
				"a missing save file starts a new game");
	}

	static void brokenSaveFileStartsANewGame() throws Exception {
		Path file = Files.createTempFile("speedtyping", ".properties");
		Files.write(file, ("levelsPassed=banana\nlives=-4\nstars=9x\ndifficulty=IMPOSSIBLE\nkeys=1:2\noutfit=a,b\n"
				+ "ghost.1=5,4,3\nhistory=x:y,12\nlayout=KLINGON\ntextSize=99\nachievements=NOPE,FIRST_STEPS\n").getBytes("UTF-8"));
		GameState s = GameState.load(file);
		check(s.getLevelsPassed() == 0, "a broken number is ignored");
		check(s.getLives() >= 1 && s.getLives() <= GameState.MAX_LIVES, "lives stay in range");
		check(s.getDifficulty() == Difficulty.BEGINNER, "an unknown difficulty is ignored");
		check(s.ghost(1) == null && s.history().isEmpty() && s.getLayout() == Layout.US, "broken extras are ignored");
		check(s.getTextSize() == GameState.TEXT_SIZES - 1, "text size stays in range");
		check(s.hasAchievement(Achievement.FIRST_STEPS) && s.achievementCount() == 1, "known trophies are kept");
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
		check("Shift".equals(Layout.US.modifier('A')) && "Shift".equals(Layout.US.modifier('?'))
				&& Layout.US.modifier('a') == null, "Shift hints are right");
		for (LevelDefinition level : LevelDefinition.all()) {
			check(level.boss == (level.stage == 10), "level " + level.number + " is a boss level only if it ends a world");
			check(level.chaseKeysPerSecond(Difficulty.BEGINNER) < level.chaseKeysPerSecond(Difficulty.EXPERT),
					"chasers are faster on Expert");
		}
	}

	static void randomKeysFollowTheLevelRules() {
		Random random = new Random(42);
		for (Layout layout : Layout.values()) {
			randomKeysFollowTheLevelRules(layout, random);
		}
	}

	static void randomKeysFollowTheLevelRules(Layout layout, Random random) {
		for (LevelDefinition level : LevelDefinition.all(layout)) {
			Set<String> differentAttempts = new HashSet<>();
			for (int attempt = 0; attempt < 60; attempt++) {
				List<Character> keys = level.generateKeys(random);
				differentAttempts.add(keys.toString());
				check(keys.size() == level.keyCount, "level " + level.number + " has " + level.keyCount + " keys");
				int focusKeys = 0;
				for (int k = 0; k < keys.size(); k++) {
					char c = keys.get(k);
					check(c > ' ' && c != 127 && !Character.isWhitespace(c), "level " + level.number + " key '" + c
							+ "' is a visible character");
					check(layout.canType(c), layout + " level " + level.number + " key '" + c + "' can be typed");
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

	static void layoutsAreConsistent() {
		for (Layout layout : Layout.values()) {
			check(layout.rows.length == 4 && layout.shiftedRows.length == 4, layout + " has four rows");
			for (int r = 0; r < 4; r++) {
				check(layout.rows[r].length() == layout.shiftedRows[r].length(), layout + " row " + r + " is complete");
			}
			check(layout.worlds().length == GameState.WORLDS, layout + " has 10 worlds");
			check(layout.letters().length() == 26, layout + " has 26 letters");
			for (char c : layout.everything().toCharArray()) {
				check(layout.canType(c), layout + " can type '" + c + "'");
				check(layout.keyFor(c) != 0, layout + " knows the key for '" + c + "'");
			}
			check(LevelDefinition.all(layout).size() == GameState.LEVEL_COUNT, layout + " has 100 levels");
		}
		check(Layout.GERMAN.top.contains("z") && Layout.GERMAN.bottom.startsWith("y"), "German swaps Y and Z");
		check(Layout.FRENCH.home.startsWith("q") && "Shift".equals(Layout.FRENCH.modifier('1')),
				"French has AZERTY rows and numbers need Shift");
		check("AltGr".equals(Layout.LATVIAN.modifier('\u0101')), "Latvian long a needs AltGr");
		check(Layout.LATVIAN.keyFor('\u0161') == 's', "Latvian s with caron is on the S key");
		check(Layout.US.keyFor('A') == 'a' && Layout.US.keyFor('!') == '1', "Shift characters belong to their key");
		check(LevelDefinition.all(Layout.LATVIAN).get(50).focus.indexOf('\u0113') >= 0, "world 6 on Latvian practises its letters");
		check(LevelDefinition.layout() == Layout.US, "the game starts with the English layout");
	}

	static void coachPicksWeakKeysMoreOften() {
		KeyStats stats = new KeyStats();
		for (char c : "asdfghjkl".toCharArray()) {
			for (int i = 0; i < 20; i++) {
				stats.hit(c, 0.4);
			}
		}
		for (int i = 0; i < 15; i++) {
			stats.miss('f');
		}
		check(stats.weight('f') > 2 && stats.weight('a') < 1.2, "a missed key weighs more, was " + stats.weight('f'));
		check(stats.weakest(3).get(0) == 'f', "f is the weakest key");
		LevelDefinition level = LevelDefinition.get(1);
		Random random = new Random(7);
		int plain = 0;
		int coached = 0;
		for (int i = 0; i < 400; i++) {
			for (char c : level.generateKeys(random)) {
				plain += c == 'f' ? 1 : 0;
			}
			List<Character> keys = level.generateKeys(random, stats);
			check(keys.size() == level.keyCount, "the coach does not change the length");
			for (int k = 0; k < keys.size(); k++) {
				coached += keys.get(k) == 'f' ? 1 : 0;
				check(k == 0 || keys.get(k) != keys.get(k - 1).charValue(), "the coach never repeats a key twice in a row");
			}
		}
		check(coached > plain * 1.5, "the coach gives more f: " + coached + " against " + plain);
	}

	static void keyStatsAreSavedAndRead() {
		KeyStats stats = new KeyStats();
		stats.hit('a', 0.5);
		stats.hit('a', -1);
		stats.miss('\u0101');
		stats.hit(';', 1.25);
		KeyStats copy = new KeyStats();
		copy.decode(stats.encode());
		check(copy.hits('a') == 2 && copy.misses('\u0101') == 1 && copy.hits(';') == 1, "key counts survive saving");
		check(Math.abs(copy.seconds('a') - 0.5) < 0.001 && Math.abs(copy.seconds(';') - 1.25) < 0.001, "key times survive saving");
		copy.decode("97:x:1;;garbage;59:1:2:3:4:5");
		check(copy.isEmpty(), "broken key statistics are ignored");
	}

	static void outfitsUnlockWithStars() {
		GameState s = new GameState();
		check(!s.wear(Outfit.Slot.HAT, 1), "the cap is locked with 0 stars");
		check(s.wear(Outfit.Slot.HAT, 0), "no hat is always allowed");
		s.completeLevel(1, 10, 3);
		s.completeLevel(2, 10, 2);
		check(s.wear(Outfit.Slot.HAT, 1), "5 stars unlock the cap");
		check(!s.wear(Outfit.Slot.BACK, 4), "wings need 300 stars");
		check(s.getOutfit().get(Outfit.Slot.HAT) == 1, "the cap is worn");
		Outfit copy = Outfit.decode(s.getOutfit().encode());
		check(copy.get(Outfit.Slot.HAT) == 1 && copy.get(Outfit.Slot.BACK) == 0, "the outfit survives saving");
		check(Outfit.decode("9,x,-1").get(Outfit.Slot.COLOUR) == 0, "a broken outfit falls back to plain");
		s.resetProgress();
		check(s.getOutfit().get(Outfit.Slot.HAT) == 0, "resetting progress takes the outfit off");
		for (Outfit.Slot slot : Outfit.Slot.values()) {
			check(slot.items.length == slot.cost.length && slot.cost[0] == 0, slot + " has a free first item");
		}
	}

	static void ghostKeepsTheFastestRun() {
		GameState s = new GameState();
		check(s.ghost(1) == null, "no ghost at first");
		double[] run = new double[10];
		for (int i = 0; i < run.length; i++) {
			run[i] = i * 0.5;
		}
		check(s.offerGhost(1, run), "the first run becomes the ghost");
		double[] slower = run.clone();
		slower[9] = 9;
		check(!s.offerGhost(1, slower), "a slower run does not replace the ghost");
		double[] faster = run.clone();
		faster[9] = 4;
		check(s.offerGhost(1, faster), "a faster run replaces the ghost");
		check(s.ghost(1)[9] == 4, "the ghost is the faster run");
	}

	static void trophiesStreaksAndHistory() {
		GameState s = new GameState();
		check(s.unlock(Achievement.FIRST_STEPS), "a new trophy is announced");
		check(!s.unlock(Achievement.FIRST_STEPS), "a trophy is only won once");
		check(s.achievementCount() == 1, "one trophy");
		for (int i = 0; i < 25; i++) {
			s.addToStreak();
		}
		s.breakStreak();
		s.addToStreak();
		check(s.streak() == 1 && s.bestStreak() == 25, "streaks break and the best is kept");
		for (int i = 0; i < 70; i++) {
			s.recordRun(100 + i, 95);
		}
		check(s.history().size() == GameState.HISTORY, "only the latest runs are kept");
		check(s.bestSpeed() == 169 && s.levelsFinished() == 70, "best speed and level count are kept");
		check(Achievement.values().length == 18, "18 trophies fill the trophy screen");
	}

	/** Every sound effect is short, never clips and ends quietly. */
	static void everyEffectSounds() {
		for (Sfx sfx : Sfx.values()) {
			float[] samples = sfx.render(1.2);
			check(samples.length > 100 && samples.length < Ambience.SAMPLE_RATE * 2, sfx + " is short");
			double peak = 0;
			for (float x : samples) {
				check(!Float.isNaN(x), sfx + " is a number");
				peak = Math.max(peak, Math.abs(x));
			}
			check(peak > 0.02 && peak < 0.95, sfx + " peak is " + peak);
			check(Math.abs(samples[samples.length - 1]) < 0.01, sfx + " ends quietly");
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
			int k = theme.ordinal();
			Outfit outfit = new Outfit(k % 6, k % 7, k % 4, k % 5);
			for (Stickman.Pose pose : Stickman.Pose.values()) {
				Stickman.draw(g, 500, 504, 1.4, k, 0, 0, theme.dark, pose, 0.7, outfit);
			}
			Chaser.draw(g, theme, 700, 504, 1234, 3.3);
			Draw.trophy(g, 900, 100, 50, Draw.GOLD, Color.BLACK);
			Draw.flame(g, 950, 100, 30, 0.5, 1);
			Draw.check(g, 1000, 100, 20, Color.WHITE);
			Draw.heart(g, 50, 50, 30, true);
			Draw.star(g, 100, 50, 20, false);
			Draw.lock(g, 150, 50, 24, Color.WHITE);
			g.dispose();
			check(image.getRGB(640, 10) != image.getRGB(640, 700), theme + " draws a sky and a ground");
		}
	}
}
