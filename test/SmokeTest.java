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
			onEdt(SmokeTest::advancedGameOverLocksLevelsAndTheyUnlockAgain);
			onEdt(SmokeTest::expertStartsAndTheClockRuns);
			Thread.sleep(6500);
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

	static void typeLevel(LevelDefinition level) {
		for (LevelDefinition.Key key : level.keys) {
			window.pressKey(key.keyCode);
		}
	}

	static void playEveryLevelOnBeginner() {
		window.showLevelSelect();
		for (LevelDefinition level : LevelDefinition.all()) {
			check(state.isUnlocked(level.number), "level " + level.number + " should be unlocked");
			window.startLevel(level.number); // also proves the background picture loads (issue #12)
			LevelPanel panel = window.currentLevel();
			window.pressKey(KeyEvent.VK_SHIFT); // ignored
			window.pressKey(KeyEvent.VK_SPACE); // one mistake: -1 point
			check(panel.getPoints() == -1, "mistake costs a point on level " + level.number);
			typeLevel(level);
			check(panel.isFinished(), "level " + level.number + " should be complete");
			window.pressKey(KeyEvent.VK_ESCAPE);
			check(window.currentScreen() instanceof LevelSelectPanel, "Esc returns to the level grid");
		}
		check(state.getLevelsPassed() == 10, "all 10 levels passed");
		check(state.totalScore() == 90, "score is 10 levels x 9 points, was " + state.totalScore());

		window.startLevel(1);
		typeLevel(LevelDefinition.get(1));
		window.pressKey(KeyEvent.VK_ESCAPE);
		check(state.totalScore() == 91, "a perfect replay of level 1 raises its best from 9 to 10, total 91, was " + state.totalScore());
	}

	static void advancedGameOverLocksLevelsAndTheyUnlockAgain() {
		state.setDifficulty(Difficulty.ADVANCED);
		window.startLevel(3);
		for (int i = 0; i < 3; i++) {
			window.pressKey(KeyEvent.VK_SPACE);
		}
		check(window.currentLevel().isFinished(), "three mistakes end the level");
		check(state.getLevelsPassed() == 0 && !state.isUnlocked(2), "game over locks the levels again");
		window.pressKey(KeyEvent.VK_ESCAPE);

		window.startLevel(1);
		typeLevel(LevelDefinition.get(1));
		check(state.isUnlocked(2), "level 2 unlocks again after game over (issue #14)");
		window.pressKey(KeyEvent.VK_ESCAPE);
	}

	static void expertStartsAndTheClockRuns() {
		state.setDifficulty(Difficulty.EXPERT);
		window.startLevel(1);
		window.pressKey(LevelDefinition.get(1).keys.get(0).keyCode);
		check(!window.currentLevel().isFinished(), "level is running");
	}

	static void expertTimesOut() {
		check(window.currentLevel().isFinished(), "Expert level ends after 5 seconds");
		check(state.getLives() == 2, "running out of time costs a life");
	}
}
