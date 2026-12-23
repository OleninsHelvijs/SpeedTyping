import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * One level of the game. All 10 levels use this class; what differs between them is the
 * LevelDefinition (background picture and which characters to practise). The characters to type
 * are picked at random every time the level starts.
 */
class LevelPanel extends BackgroundPanel implements GameScreen {
	private static final long serialVersionUID = 1L;

	private static final Color KEY_TODO = Color.BLACK;
	private static final Color KEY_NEXT = new Color(200, 0, 0);
	private static final Color KEY_DONE = new Color(0, 140, 0);
	private static final int FIRST_KEY_X = 115;
	private static final int KEY_SPACING = 100;
	private static final int KEY_Y = 100;
	private static final int CHARACTER_Y = 500;
	private static final Random RANDOM = new Random();
	private static final String OUT_OF_LIVES = "Out of lives! Final score: %d. All levels are locked again.";

	private final transient GameWindow window;
	private final transient GameState state;
	private final transient LevelDefinition level;
	private final transient List<Character> keys;

	private final JLabel[] keyLabels;
	private final StickmanRunner runner = new StickmanRunner();
	private final JLabel[] hearts = new JLabel[GameState.MAX_LIVES];
	private final JLabel timeLabel;
	private final JLabel pointsLabel;
	private final JLabel messageLabel;
	private final JLabel resultLabel;
	private final JButton backButton;
	/** Expert countdown. A Swing timer runs on the UI thread, so it can update labels safely. */
	private final Timer countdown = new Timer(1000, e -> tick());

	private int position;
	private int points;
	private int secondsLeft;
	private boolean finished;

	LevelPanel(GameWindow window, GameState state, LevelDefinition level) {
		super(level.background);
		this.window = window;
		this.state = state;
		this.level = level;
		this.keys = level.generateKeys(RANDOM);

		JLabel title = Ui.label("Level " + level.number + ": " + level.name, Color.BLACK, Ui.font(Font.BOLD, 30));
		title.setBounds(20, 20, 430, 40);
		add(title);

		timeLabel = Ui.centeredLabel("", Color.ORANGE.darker(), Ui.font(Font.BOLD | Font.ITALIC, 40));
		timeLabel.setBounds(460, 10, 420, 60);
		add(timeLabel);

		pointsLabel = Ui.label("", Color.BLACK, Ui.font(Font.BOLD, 28));
		pointsLabel.setHorizontalAlignment(SwingConstants.RIGHT);
		pointsLabel.setBounds(GameWindow.WIDTH - 300, 20, 280, 40);
		add(pointsLabel);

		keyLabels = new JLabel[keys.size()];
		for (int i = 0; i < keyLabels.length; i++) {
			JLabel key = Ui.centeredLabel(String.valueOf(keys.get(i)), KEY_TODO,
					new Font("Arial Black", Font.BOLD | Font.ITALIC, 35));
			key.setBounds(xFor(i), KEY_Y, KEY_SPACING, 50);
			add(key);
			keyLabels[i] = key;
		}

		messageLabel = Ui.centeredLabel("", Color.RED.darker(), Ui.font(Font.BOLD | Font.ITALIC, 70));
		messageLabel.setBounds(0, 210, GameWindow.WIDTH, 90);
		add(messageLabel);

		resultLabel = Ui.centeredLabel("", Color.RED.darker(), Ui.font(Font.BOLD, 34));
		resultLabel.setBounds(0, 310, GameWindow.WIDTH, 50);
		add(resultLabel);

		backButton = Ui.button("Back", Color.RED.darker(), 35, e -> leave());
		backButton.setBounds(GameWindow.WIDTH / 2 - 100, 390, 200, 55);
		backButton.setVisible(false);
		add(backButton);

		runner.placeAt(xFor(0), CHARACTER_Y);
		add(runner);

		for (int i = 0; i < hearts.length; i++) {
			hearts[i] = new JLabel(Assets.icon("Lifes.png", 95, 95));
			hearts[i].setBounds(10 + 100 * i, 615, 95, 95);
			add(hearts[i]);
		}

		showKeys();
		showPoints();
		showHearts(state.getLives());
	}

	private static int xFor(int keyIndex) {
		return FIRST_KEY_X + KEY_SPACING * keyIndex;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			leave();
		}
		return true;
	}

	/**
	 * Compares the character typed (not the physical key), so capitals and symbols work on any
	 * keyboard layout. Shift, Ctrl and Alt on their own type nothing, so they are never mistakes.
	 */
	@Override
	public boolean keyTyped(char c) {
		if (!finished && !isControlCharacter(c)) {
			if (c == keys.get(position)) {
				correctKey();
			} else {
				wrongKey();
			}
		}
		return true;
	}

	private void correctKey() {
		if (position == 0) {
			startCountdown();
		}
		position++;
		points++;
		if (position == keyLabels.length) {
			complete();
		} else {
			runner.moveTo(xFor(position));
		}
		showKeys();
		showPoints();
	}

	private void wrongKey() {
		points--;
		showPoints();
		loseLife(null);
	}

	private void startCountdown() {
		int limit = state.getDifficulty().secondsPerLevel;
		if (limit > 0) {
			secondsLeft = limit;
			showTime();
			countdown.start();
		}
	}

	private void tick() {
		secondsLeft--;
		showTime();
		if (secondsLeft <= 0 && !finished) {
			countdown.stop();
			loseLife("Time's Up");
		}
	}

	/**
	 * Takes a life if the difficulty uses lives. Ends the level when that was the last life,
	 * or straight away when failTitle is given (e.g. the time ran out).
	 */
	private void loseLife(String failTitle) {
		int scoreBefore = state.totalScore();
		boolean gameOver = state.loseLife();
		showHearts(gameOver ? 0 : state.getLives());
		if (gameOver) {
			finish(failTitle != null ? failTitle : "Level Failed", String.format(OUT_OF_LIVES, scoreBefore));
		} else if (failTitle != null) {
			String detail = state.getDifficulty().usesLives ? "You lost a life. " : "";
			finish(failTitle, detail + "Press Back to try again.");
		}
	}

	private void complete() {
		int earned = Math.max(points, 0);
		state.completeLevel(level.number, earned);
		showHearts(state.getLives());
		finish("Level Complete", "Score: " + earned + "     Total: " + state.totalScore());
	}

	private void finish(String title, String detail) {
		finished = true;
		countdown.stop();
		runner.stop();
		runner.setVisible(false);
		messageLabel.setText(title);
		resultLabel.setText(detail);
		backButton.setVisible(true);
		showKeys();
		repaint();
	}

	private void leave() {
		stop();
		window.showLevelSelect();
	}

	/** Stops the countdown and the runner; called when the level is closed. */
	void stop() {
		countdown.stop();
		runner.stop();
	}

	private void showKeys() {
		for (int i = 0; i < keyLabels.length; i++) {
			Color color = i < position ? KEY_DONE : (i == position && !finished ? KEY_NEXT : KEY_TODO);
			keyLabels[i].setForeground(color);
		}
	}

	private void showPoints() {
		pointsLabel.setText("Points: " + points);
	}

	private void showTime() {
		timeLabel.setText("Time remaining: " + secondsLeft);
	}

	private void showHearts(int lives) {
		boolean usesLives = state.getDifficulty().usesLives;
		for (int i = 0; i < hearts.length; i++) {
			hearts[i].setVisible(usesLives && i < lives);
		}
	}

	/** Esc, Enter, Backspace, Tab and Ctrl+key combinations type control characters; ignore them. */
	private static boolean isControlCharacter(char c) {
		return c < ' ' || c == 127 || c == KeyEvent.CHAR_UNDEFINED;
	}

	// Read by the automated tests.
	boolean isFinished() {
		return finished;
	}

	int getPoints() {
		return points;
	}

	List<Character> keys() {
		return keys;
	}

	StickmanRunner runner() {
		return runner;
	}
}
