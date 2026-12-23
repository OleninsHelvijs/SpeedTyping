import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.border.Border;

/** The grid of 10 levels. Green = playable, red = locked. */
class LevelSelectPanel extends BackgroundPanel implements GameScreen {
	private static final long serialVersionUID = 1L;

	private static final Border UNLOCKED = BorderFactory.createDashedBorder(Color.GREEN, 12, 1, 1, true);
	private static final Border LOCKED = BorderFactory.createDashedBorder(Color.RED, 12, 1, 1, true);

	private final transient GameWindow window;
	private final transient GameState state;
	private final JButton[] levelButtons = new JButton[GameState.LEVEL_COUNT];
	private final JLabel status;

	LevelSelectPanel(GameWindow window, GameState state) {
		super("profile_BG.jpg");
		this.window = window;
		this.state = state;

		for (int i = 0; i < GameState.LEVEL_COUNT; i++) {
			int level = i + 1;
			JButton button = Ui.button(String.valueOf(level), Color.BLACK, 55, e -> {
				if (state.isUnlocked(level)) {
					window.startLevel(level);
				}
			});
			button.setBounds(70 + 210 * (i % 5), 60 + 250 * (i / 5), 180, 180);
			add(button);
			levelButtons[i] = button;
		}

		JButton back = Ui.button("Back", Color.RED.darker(), 35, e -> window.showMenu());
		back.setBounds(20, 620, 200, 55);
		add(back);

		status = Ui.label("", Color.BLACK, Ui.font(Font.BOLD, 28));
		status.setBounds(260, 620, 900, 55);
		add(status);
	}

	@Override
	public void onShow() {
		for (int i = 0; i < levelButtons.length; i++) {
			int level = i + 1;
			JButton button = levelButtons[i];
			button.setBorder(state.isUnlocked(level) ? UNLOCKED : LOCKED);
			button.setToolTipText(state.isUnlocked(level) ? null : "Finish level " + (level - 1) + " to unlock");
			String best = state.isCompleted(level) ? "<br>best " + state.bestScore(level) : "";
			button.setText("<html><center>" + level + "<br><span style='font-size:14px'>"
					+ LevelDefinition.get(level).name + best + "</span></center></html>");
		}
		String lives = state.getDifficulty().usesLives ? "     Lives: " + state.getLives() : "";
		status.setText("Difficulty: " + state.getDifficulty().label + lives + "     Score: " + state.totalScore());
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			window.showMenu();
			return true;
		}
		return false;
	}
}
