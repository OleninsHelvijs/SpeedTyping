import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Opens the real game window and plays it with simulated key presses. Along the way it saves
 * screenshots of every screen at several monitor sizes into the screenshots folder.
 * Needs a screen; on Linux CI it runs under a virtual one: xvfb-run java -ea -cp out:test-out SmokeTest
 */
public class SmokeTest {
	private static GameWindow window;
	private static final GameState state = new GameState();
	private static final File SHOTS = new File("screenshots");
	private static int shots;

	interface Step {
		void run() throws Exception;
	}

	public static void main(String[] args) {
		try {
			if (GraphicsEnvironment.isHeadless()) {
				throw new AssertionError("SmokeTest needs a display (use xvfb-run on Linux)");
			}
			SHOTS.mkdirs();
			state.setFullscreen(false);
			onEdt(() -> {
				window = new GameWindow(state);
				window.setVisible(true);
			});
			onEdt(SmokeTest::menuAndOptions);
			onEdt(SmokeTest::pauseMenu);
			onEdt(SmokeTest::playEveryLevelOnBeginner);
			onEdt(SmokeTest::levelsGetNewKeysEachTime);
			onEdt(SmokeTest::runnerRunsToTheNextKey);
			onEdt(SmokeTest::resultButtonsWork);
			onEdt(SmokeTest::levelSelectWorksWithTheKeyboard);
			onEdt(SmokeTest::advancedGameOverRestartsTheWorld);
			onEdt(SmokeTest::expertTimesOut);
			onEdt(SmokeTest::fullScreenToggles);
			onEdt(SmokeTest::soundSettings);
			onEdt(SmokeTest::bossChaseCatchesYou);
			onEdt(SmokeTest::wardrobeDressesTheRunner);
			onEdt(SmokeTest::latvianLayout);
			onEdt(SmokeTest::ghostRaceAndAccessibility);
			onEdt(SmokeTest::statsAndTrophies);
			saveSoundSamples();
			onEdt(() -> window.shutdown());
			System.out.println("SmokeTest: passed, " + shots + " screenshots in " + SHOTS.getAbsolutePath());
			System.exit(0);
		} catch (Throwable t) {
			t.printStackTrace();
			System.exit(1);
		}
	}

	static void onEdt(Step step) throws Exception {
		Throwable[] failure = new Throwable[1];
		SwingUtilities.invokeAndWait(() -> {
			try {
				step.run();
			} catch (Throwable t) {
				failure[0] = t;
			}
		});
		if (failure[0] != null) {
			throw new RuntimeException(failure[0]);
		}
	}

	static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	/** Saves the current screen as it would look on a 1280 x 720 monitor (and other sizes if given). */
	static void shot(String name, int... sizes) throws Exception {
		int[] all = sizes.length == 0 ? new int[] { 1280, 720 } : sizes;
		for (int i = 0; i + 1 < all.length; i += 2) {
			String file = String.format("%02d-%s-%dx%d.png", ++shots, name, all[i], all[i + 1]);
			ImageIO.write(window.screenshot(all[i], all[i + 1]), "png", new File(SHOTS, file));
		}
	}

	/** Types the rest of the current level's keys. */
	static void typeRest() {
		LevelScene level = window.currentLevel();
		for (int i = level.position(); i < level.keys().size(); i++) {
			window.typeChar(level.keys().get(i));
		}
	}

	static void menuAndOptions() throws Exception {
		check(window.currentScreen() instanceof MenuScene, "the game opens on the menu");
		window.advance(1.2);
		shot("menu", 1280, 720, 1920, 1080, 2560, 1080, 1024, 768);
		window.advance(7.5); // halfway through the fade to the next world
		shot("menu-fade");
		for (int i = 0; i < 4; i++) {
			window.pressKey(KeyEvent.VK_DOWN); // Stats, Trophies, Wardrobe, Options
		}
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentScreen() instanceof OptionsScene, "Down four times + Enter opens Options");
		window.advance(0.5);
		shot("options", 1280, 720, 1440, 900);
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(window.currentScreen() instanceof MenuScene, "Esc goes back to the menu");
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentScreen() instanceof LevelSelectScene, "Enter on Play opens the levels");
		window.advance(0.5);
		shot("levels-new-game");
	}

	static void playEveryLevelOnBeginner() throws Exception {
		int expected = 0;
		for (LevelDefinition level : LevelDefinition.all()) {
			check(state.isUnlocked(level.number), "level " + level.number + " should be unlocked");
			window.startLevel(level.number);
			LevelScene scene = window.currentLevel();
			check(scene.keys().size() == level.keyCount, "level " + level.number + " shows " + level.keyCount + " keys");
			window.pressKey(KeyEvent.VK_SHIFT); // ignored: Shift alone types nothing
			window.typeChar((char) 27); // ignored: Esc also sends a control character
			check(scene.getPoints() == 0, "Shift and control characters are not mistakes");
			if (level.stage == 1) {
				// One screenshot of every world, mid-level.
				for (int i = 0; i < 3; i++) {
					window.typeChar(scene.keys().get(i));
				}
				window.advance(0.6);
				shot("world" + level.world + "-playing");
			}
			window.typeChar(' '); // one mistake: -1 point
			check(scene.isFinished() == false, "a mistake on Beginner does not end the level");
			typeRest();
			check(scene.isFinished() && scene.outcome() == LevelScene.Outcome.COMPLETE,
					"level " + level.number + " should be complete");
			expected += level.keyCount - 1;
			if (level.number == 1) {
				window.advance(1.5);
				shot("level-complete");
			}
			window.pressKey(KeyEvent.VK_ESCAPE);
			check(window.currentScreen() instanceof LevelSelectScene, "Esc returns to the levels");
			if (level.number == 23) {
				window.currentScreen().onShow();
				window.advance(0.5);
				shot("levels-world3", 1280, 720, 1920, 1200);
			}
		}
		check(state.getLevelsPassed() == 100, "all 100 levels passed");
		check(state.totalScore() == expected, "score is the sum of each level's keys minus 1, was " + state.totalScore());
		check(state.totalStars() == 200, "one mistake per level gives 2 stars each, was " + state.totalStars());

		window.startLevel(1);
		typeRest();
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(state.totalScore() == expected + 1, "a perfect replay of level 1 raises its best by 1");
		check(state.bestStars(1) == 3, "a perfect replay gives 3 stars");
		check(state.hasAchievement(Achievement.CHAMPION) && state.hasAchievement(Achievement.UNTOUCHABLE)
				&& state.hasAchievement(Achievement.CLEAN_RUN), "finishing everything wins trophies");
		check(window.toastsShowing() > 0, "trophy banners pop up");
	}

	static void pauseMenu() throws Exception {
		window.startLevel(1);
		LevelScene level = window.currentLevel();
		window.typeChar(level.keys().get(0));
		window.advance(0.1);
		double x = level.runnerX();
		KeyEvent esc = new KeyEvent(window, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ESCAPE, (char) 27);
		window.handleKey(esc);
		window.handleKey(esc); // key repeat while held down
		window.handleKey(new KeyEvent(window, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ESCAPE, (char) 27));
		check(window.currentLevel() == level, "Esc keeps the current run");
		window.typeChar(level.keys().get(1));
		window.typeChar(' ');
		window.advance(1);
		check(level.runnerX() == x && level.position() == 1 && level.getPoints() == 1,
				"pausing stops the runner and ignores typing");
		shot("paused", 1280, 720, 640, 400);
		window.handleKey(new KeyEvent(window, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_SPACE, ' '));
		window.typeChar(' '); // Space also sends a typed character after pressing Resume.
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.typeChar(' '); // Space is still held down.
		window.handleKey(new KeyEvent(window, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_SPACE, ' '));
		window.typeChar(level.keys().get(1));
		check(level.position() == 2 && level.getPoints() == 2, "Resume continues at the same key without a mistake");
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.pressKey(KeyEvent.VK_DOWN);
		window.pressKey(KeyEvent.VK_ENTER);
		LevelScene fresh = window.currentLevel();
		check(fresh != level && fresh.number() == 1 && fresh.position() == 0, "Restart starts the same level again");
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.pressKey(KeyEvent.VK_UP);
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentScreen() instanceof LevelSelectScene, "Level select leaves the paused level");
	}

	static void levelsGetNewKeysEachTime() {
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < 5; i++) {
			window.startLevel(1);
			seen.add(window.currentLevel().keys().toString());
			window.pressKey(KeyEvent.VK_ESCAPE);
		}
		check(seen.size() > 1, "starting a level again gives new keys");
	}

	static void runnerRunsToTheNextKey() throws Exception {
		window.startLevel(45);
		LevelScene level = window.currentLevel();
		check(level.runnerX() == 0, "the runner starts at the first key");
		window.typeChar(level.keys().get(0));
		window.advance(1.0);
		check(Math.abs(level.runnerX() - level.keyX(1)) < 0.01, "the runner reaches the next key");
		window.typeChar('\u00e9'); // never in a level: a mistake
		window.advance(0.1);
		shot("mistake");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	static void resultButtonsWork() {
		window.startLevel(5);
		typeRest();
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentLevel().number() == 5, "Enter right after finishing is ignored, so fast typists see the result");
		window.advance(0.5);
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentLevel().number() == 6, "Enter goes to the next level");
		typeRest();
		window.advance(0.5);
		window.pressKey(KeyEvent.VK_R);
		check(window.currentLevel().number() == 6 && !window.currentLevel().isFinished(), "R plays the level again");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	static void levelSelectWorksWithTheKeyboard() throws Exception {
		window.showLevelSelect();
		window.pressKey(KeyEvent.VK_PAGE_UP); // world 10 -> 9, level 100 -> 90
		window.pressKey(KeyEvent.VK_UP); // 85
		window.pressKey(KeyEvent.VK_RIGHT); // 86
		window.advance(0.1);
		shot("levels-sliding");
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentScreen() instanceof LevelScene, "Enter plays the selected level");
		check(window.currentLevel().number() == 86, "Page Up, Up and Right select level 86, was "
				+ window.currentLevel().number());
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.pressKey(KeyEvent.VK_UP);
		window.pressKey(KeyEvent.VK_ENTER);
		window.currentScreen().mouseWheel(-1);
		window.currentScreen().mouseMoved(640, 300);
		window.advance(0.5);
		shot("levels-world9");
	}

	static void advancedGameOverRestartsTheWorld() throws Exception {
		state.setDifficulty(Difficulty.ADVANCED);
		window.startLevel(95);
		for (int i = 1; i < GameState.MAX_LIVES; i++) {
			window.typeChar(' ');
		}
		check(!window.currentLevel().isFinished(), "the level goes on while lives are left");
		window.advance(0.5);
		shot("advanced-one-life-left");
		window.typeChar(' ');
		check(window.currentLevel().outcome() == LevelScene.Outcome.GAME_OVER, "losing the last life ends the level");
		check(state.getLevelsPassed() == 90 && state.isUnlocked(91) && !state.isUnlocked(92),
				"game over goes back to the start of world 10");
		window.advance(1.0);
		shot("game-over");
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentLevel().number() == 91, "Restart world starts level 91");
		typeRest();
		check(state.isUnlocked(92), "level 92 unlocks again after game over (issue #14)");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	static void expertTimesOut() throws Exception {
		state.setDifficulty(Difficulty.EXPERT);
		window.startLevel(1);
		window.advance(0.3);
		shot("expert-ready");
		LevelScene level = window.currentLevel();
		window.typeChar(level.keys().get(0));
		window.advance(LevelDefinition.get(1).expertSeconds - 6);
		check(!level.isFinished(), "the level is still running");
		shot("expert-hurry");
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.advance(30);
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.advance(5);
		check(window.currentLevel() == level && !level.isFinished(), "pausing preserves the remaining time");
		window.advance(2);
		check(level.isFinished() && level.outcome() == LevelScene.Outcome.TIME_UP, "Expert level ends when the time is up");
		check(state.getLives() == GameState.MAX_LIVES - 1, "running out of time costs a life");
		shot("time-up");
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.showMenu();
	}

	static void soundSettings() throws Exception {
		window.pressKey(KeyEvent.VK_F9);
		check(!state.isSoundOn(), "F9 turns the sound off");
		window.pressKey(KeyEvent.VK_F9);
		check(state.isSoundOn(), "F9 turns the sound on again");
		check(Sound.ambientTarget(true, false) == 1, "the background is at full level while playing");
		check(Sound.ambientTarget(true, true) == 0.3, "the background is quieter while paused");
		check(Sound.ambientTarget(false, true) == 0 && Sound.ambientTarget(false, false) == 0,
				"sound turned off stays silent, paused or not");
		window.showOptions();
		window.advance(0.3);
		shot("options-sound", 1280, 720);
		window.showMenu();
	}

	static void bossChaseCatchesYou() throws Exception {
		state.setDifficulty(Difficulty.BEGINNER);
		window.startLevel(10);
		LevelScene level = window.currentLevel();
		window.advance(0.5);
		shot("boss-ready");
		window.typeChar(level.keys().get(0));
		window.advance(5);
		check(!level.isFinished(), "the chaser needs time to catch up");
		shot("boss-chase");
		for (WindowFocusListener listener : window.getWindowFocusListeners()) {
			listener.windowLostFocus(new WindowEvent(window, WindowEvent.WINDOW_LOST_FOCUS));
		}
		window.advance(10);
		check(!level.isFinished(), "losing window focus stops the chaser");
		shot("boss-paused");
		window.pressKey(KeyEvent.VK_ENTER);
		window.advance(10);
		check(level.isFinished() && level.outcome() == LevelScene.Outcome.CAUGHT, "standing still gets you caught");
		check(level.pose() == Stickman.Pose.TIRED, "the runner catches his breath");
		window.advance(1);
		shot("boss-caught");
		window.pressKey(KeyEvent.VK_ENTER);
		check(window.currentLevel().number() == 10 && !window.currentLevel().isFinished(), "Enter tries the boss again");
		typeRest();
		check(window.currentLevel().outcome() == LevelScene.Outcome.COMPLETE, "typing fast outruns the chaser");
		window.advance(1.5);
		check(window.currentLevel().pose() == Stickman.Pose.CHEER, "the runner cheers at the finish");
		shot("boss-escaped");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	static void wardrobeDressesTheRunner() throws Exception {
		window.showWardrobe();
		check(state.totalStars() >= 70, "enough stars for the cape, was " + state.totalStars());
		window.pressKey(KeyEvent.VK_RIGHT); // colour: Ocean
		window.pressKey(KeyEvent.VK_DOWN);
		window.pressKey(KeyEvent.VK_RIGHT); // hat: Cap
		window.pressKey(KeyEvent.VK_RIGHT); // Headband
		window.pressKey(KeyEvent.VK_RIGHT); // Party hat
		window.pressKey(KeyEvent.VK_DOWN);
		window.pressKey(KeyEvent.VK_RIGHT); // neck: Scarf
		window.pressKey(KeyEvent.VK_DOWN);
		window.pressKey(KeyEvent.VK_RIGHT); // back: Backpack
		window.pressKey(KeyEvent.VK_RIGHT); // Cape
		Outfit worn = state.getOutfit();
		check(worn.get(Outfit.Slot.COLOUR) == 1 && worn.get(Outfit.Slot.HAT) == 3 && worn.get(Outfit.Slot.NECK) == 1
				&& worn.get(Outfit.Slot.BACK) == 2, "the wardrobe dresses the runner, was " + worn.encode());
		window.advance(1);
		shot("wardrobe", 1280, 720, 1920, 1080);
		window.pressKey(KeyEvent.VK_RIGHT); // Jetpack
		window.pressKey(KeyEvent.VK_RIGHT); // Wings: locked
		check(state.getOutfit().get(Outfit.Slot.BACK) != 4, "locked wings are not kept");
		window.advance(0.5);
		shot("wardrobe-locked");
		window.pressKey(KeyEvent.VK_LEFT); // back to the jetpack
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(window.currentScreen() instanceof MenuScene, "Esc leaves the wardrobe");
		window.advance(0.5);
		shot("menu-dressed");
		window.startLevel(22);
		LevelScene level = window.currentLevel();
		for (int i = 0; i < 4; i++) {
			window.typeChar(level.keys().get(i));
			window.advance(0.12);
		}
		shot("dressed-run");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	static void latvianLayout() throws Exception {
		state.setLayout(Layout.LATVIAN);
		window.startLevel(51);
		LevelScene level = window.currentLevel();
		boolean latvian = false;
		for (char c : level.keys()) {
			latvian |= Layout.LATVIAN.extra.indexOf(c) >= 0;
		}
		check(latvian, "world 6 on the Latvian layout practises Latvian letters: " + level.keys());
		int i = 0;
		while (Layout.LATVIAN.extra.indexOf(level.keys().get(i)) < 0) {
			window.typeChar(level.keys().get(i++));
		}
		window.advance(0.6);
		shot("latvian-altgr-hint");
		typeRest();
		check(level.outcome() == LevelScene.Outcome.COMPLETE, "Latvian letters can be typed");
		window.pressKey(KeyEvent.VK_ESCAPE);
		state.setLayout(Layout.US);
	}

	static void ghostRaceAndAccessibility() throws Exception {
		state.resetProgress();
		check(state.ghost(1) == null, "resetting progress clears the ghosts");
		window.startLevel(1);
		LevelScene first = window.currentLevel();
		for (char c : first.keys()) {
			window.typeChar(c);
			window.advance(0.4);
		}
		check(state.ghost(1) != null, "the first run becomes the ghost");
		window.pressKey(KeyEvent.VK_R);
		LevelScene race = window.currentLevel();
		check(race.hasGhost(), "the replay races the ghost");
		for (int i = 0; i < 4; i++) {
			window.typeChar(race.keys().get(i));
			window.advance(0.25);
		}
		shot("ghost-race");
		for (int i = 4; i < race.keys().size(); i++) {
			window.typeChar(race.keys().get(i));
			window.advance(0.25);
		}
		check(state.hasAchievement(Achievement.BEAT_YOURSELF), "beating the ghost wins a trophy");
		window.advance(1.5);
		shot("ghost-beaten");
		window.pressKey(KeyEvent.VK_ESCAPE);

		state.setHighContrast(true);
		state.setTextSize(2);
		window.startLevel(1);
		LevelScene big = window.currentLevel();
		window.typeChar(big.keys().get(0));
		window.typeChar(big.keys().get(1));
		window.advance(0.6);
		shot("high-contrast-extra-large", 1280, 720, 1920, 1080);
		window.typeChar('#'); // a mistake: the runner stumbles
		window.advance(0.1);
		check(big.pose() == Stickman.Pose.STUMBLE, "a mistake makes the runner stumble");
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.showOptions();
		window.advance(0.3);
		shot("options-high-contrast");
		state.setHighContrast(false);
		state.setTextSize(0);
		window.advance(0.1);
		shot("options");
		window.showMenu();
	}

	static void statsAndTrophies() throws Exception {
		window.showStats();
		window.advance(0.5);
		check(state.keyStats().totalHits() > 1000, "every key typed is counted");
		shot("stats", 1280, 720, 1920, 1080);
		window.pressKey(KeyEvent.VK_ESCAPE);
		window.showTrophies();
		window.advance(0.5);
		shot("trophies");
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(window.currentScreen() instanceof MenuScene, "Esc leaves the trophies");
	}

	/** Saves 15 seconds of each world's sound next to the screenshots, so you can listen to them. */
	static void saveSoundSamples() throws Exception {
		File folder = new File(SHOTS, "sounds");
		folder.mkdirs();
		float[] samples = new float[Ambience.SAMPLE_RATE * 15];
		for (Theme theme : Theme.values()) {
			new Ambience(theme, 5).render(samples, samples.length);
			byte[] bytes = new byte[samples.length * 2];
			for (int i = 0; i < samples.length; i++) {
				int s = Math.round(samples[i] * 1.3f * 32767);
				bytes[2 * i] = (byte) s;
				bytes[2 * i + 1] = (byte) (s >> 8);
			}
			javax.sound.sampled.AudioFormat format = new javax.sound.sampled.AudioFormat(Ambience.SAMPLE_RATE, 16, 1, true, false);
			javax.sound.sampled.AudioInputStream stream = new javax.sound.sampled.AudioInputStream(
					new java.io.ByteArrayInputStream(bytes), format, samples.length);
			javax.sound.sampled.AudioSystem.write(stream, javax.sound.sampled.AudioFileFormat.Type.WAVE,
					new File(folder, theme.name().toLowerCase() + ".wav"));
		}
	}

	static void fullScreenToggles() {
		window.pressKey(KeyEvent.VK_F11);
		check(window.isFullscreen() && state.isFullscreen(), "F11 switches to full screen");
		check(window.isVisible(), "the window is still showing");
		window.pressKey(KeyEvent.VK_F11);
		check(!window.isFullscreen(), "F11 switches back to a window");
	}
}
