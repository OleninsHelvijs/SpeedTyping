import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import javax.swing.SwingUtilities;

/**
 * Opens the real game window and plays it with simulated key presses.
 * Needs a screen; on Linux CI it runs under a virtual one: xvfb-run java -ea -cp out:test-out SmokeTest
 */
public class SmokeTest {
	private static GameWindow window;
	private static final GameState state = new GameState();

	interface Step {
		void run() throws Exception;
	}

	public static void main(String[] args) {
		try {
			if (GraphicsEnvironment.isHeadless()) {
				throw new AssertionError("SmokeTest needs a display (use xvfb-run on Linux)");
			}
			onEdt(() -> {
				window = new GameWindow(state);
				window.setVisible(true);
			});
			onEdt(SmokeTest::playEveryLevelOnBeginner);
			onEdt(SmokeTest::levelsGetNewKeysEachTime);
			onEdt(SmokeTest::runnerAnimatesAndFollowsTheKeys);
			Thread.sleep(1500);
			onEdt(SmokeTest::runnerArrived);
			onEdt(SmokeTest::advancedGameOverLocksLevelsAndTheyUnlockAgain);
			onEdt(SmokeTest::expertStartsAndTheClockRuns);
			Thread.sleep(Difficulty.EXPERT.secondsPerLevel * 1000L + 1500);
			onEdt(SmokeTest::expertTimesOut);
			onEdt(() -> window.dispose());
			System.out.println("SmokeTest: passed");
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

	/** Types the keys the current level is showing. */
	static void typeLevel() {
		for (char c : window.currentLevel().keys()) {
			window.typeChar(c);
		}
	}

	static void playEveryLevelOnBeginner() {
		window.showLevelSelect();
		for (LevelDefinition level : LevelDefinition.all()) {
			check(state.isUnlocked(level.number), "level " + level.number + " should be unlocked");
			window.startLevel(level.number); // also proves the background picture loads (issue #12)
			LevelPanel panel = window.currentLevel();
			window.pressKey(KeyEvent.VK_SHIFT); // ignored: Shift alone types nothing
			window.typeChar((char) 27); // ignored: Esc also sends a control character
			check(panel.getPoints() == 0, "Shift and control characters are not mistakes");
			window.typeChar(' '); // one mistake: -1 point
			check(panel.getPoints() == -1, "mistake costs a point on level " + level.number);
			typeLevel();
			check(panel.isFinished(), "level " + level.number + " should be complete");
			window.pressKey(KeyEvent.VK_ESCAPE);
			check(window.currentScreen() instanceof LevelSelectPanel, "Esc returns to the level grid");
		}
		check(state.getLevelsPassed() == 10, "all 10 levels passed");
		check(state.totalScore() == 90, "score is 10 levels x 9 points, was " + state.totalScore());

		window.startLevel(1);
		typeLevel();
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(state.totalScore() == 91, "a perfect replay of level 1 raises its best from 9 to 10, total 91, was " + state.totalScore());
	}

	static void levelsGetNewKeysEachTime() {
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (int i = 0; i < 5; i++) {
			window.startLevel(1);
			seen.add(window.currentLevel().keys().toString());
			window.pressKey(KeyEvent.VK_ESCAPE);
		}
		check(seen.size() > 1, "starting a level again gives new keys");
	}

	static void advancedGameOverLocksLevelsAndTheyUnlockAgain() {
		state.setDifficulty(Difficulty.ADVANCED);
		window.startLevel(3);
		for (int i = 1; i < GameState.MAX_LIVES; i++) {
			window.typeChar(' ');
		}
		check(!window.currentLevel().isFinished(), "the level goes on while lives are left");
		window.typeChar(' ');
		check(window.currentLevel().isFinished(), "losing the last life ends the level");
		check(state.getLevelsPassed() == 0 && !state.isUnlocked(2), "game over locks the levels again");
		window.pressKey(KeyEvent.VK_ESCAPE);

		window.startLevel(1);
		typeLevel();
		check(state.isUnlocked(2), "level 2 unlocks again after game over (issue #14)");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	/** The stick figure is animated and runs to the next key after a correct key. */
	static void runnerAnimatesAndFollowsTheKeys() throws Exception {
		window.startLevel(1);
		StickmanRunner runner = window.currentLevel().runner();
		check(runner.isAnimating(), "the runner is animated while the level is on screen");
		int start = runner.getX();
		window.typeChar(window.currentLevel().keys().get(0));
		check(runner.targetX() > start, "a correct key sends the runner to the next key");
	}

	static void runnerArrived() {
		StickmanRunner runner = window.currentLevel().runner();
		check(runner.framesDrawn() > 5, "the runner animation ticks, frames: " + runner.framesDrawn());
		check(runner.getX() == runner.targetX(), "the runner reaches the next key");
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(!runner.isAnimating(), "leaving the level stops the runner");
	}

	static void expertStartsAndTheClockRuns() {
		state.setDifficulty(Difficulty.EXPERT);
		window.startLevel(1);
		window.typeChar(window.currentLevel().keys().get(0));
		check(!window.currentLevel().isFinished(), "level is running");
	}

	static void expertTimesOut() {
		check(window.currentLevel().isFinished(), "Expert level ends when the time is up");
		check(state.getLives() == GameState.MAX_LIVES - 1, "running out of time costs a life");
	}
}
