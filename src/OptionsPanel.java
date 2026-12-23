import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Difficulty choice and help. Save keeps the choice (also for the next start); Back discards it. */
class OptionsPanel extends BackgroundPanel implements GameScreen {
	private static final long serialVersionUID = 1L;

	private static final String HELP = "Type the characters shown at the top of the screen, from left to right."
			+ " They are new every time you play a level. Capitals and symbols need Shift."
			+ "<br><br>Levels: home row, top row, bottom row, numbers, capitals, mixed, punctuation,"
			+ " Shift + numbers, symbols, everything."
			+ "<br><br>Esc leaves a level or goes back one screen. Leaving a level before finishing it"
			+ " does not save that attempt.";
	private static final int INFO_WIDTH = 700;

	private final transient GameWindow window;
	private final transient GameState state;
	private final JLabel info;
	private final Map<Difficulty, JButton> buttons = new EnumMap<>(Difficulty.class);
	private Difficulty selected;

	OptionsPanel(GameWindow window, GameState state) {
		super("Launcher_BG.jpg");
		this.window = window;
		this.state = state;

		JLabel heading = Ui.label("Difficulty:", Color.YELLOW.darker(), Ui.font(Font.BOLD, 35));
		heading.setBounds(80, 60, 300, 50);
		add(heading);

		Color[] colors = { Color.BLUE.brighter(), Color.ORANGE.darker(), Color.RED };
		int y = 140;
		for (Difficulty d : Difficulty.values()) {
			JButton button = Ui.button(d.label, colors[d.ordinal()], 35, e -> select(d));
			button.setBounds(40, y, 300, 55);
			add(button);
			buttons.put(d, button);
			y += 100;
		}

		info = Ui.centeredLabel("", Color.CYAN.darker(), Ui.font(Font.BOLD, 28));
		info.setVerticalAlignment(SwingConstants.CENTER);
		info.setBorder(BorderFactory.createDashedBorder(Color.YELLOW, 4, 2, 3, false));
		info.setBounds(380, 60, 780, 460);
		add(info);

		JButton back = Ui.button("Back", Color.RED.darker(), 35, e -> window.showMenu());
		back.setBounds(20, 620, 200, 55);
		add(back);

		JButton help = Ui.button("Key Bindings", Color.YELLOW.darker(), 35, e -> info.setText(Ui.wrap(HELP, INFO_WIDTH)));
		help.setBounds(GameWindow.WIDTH / 2 - 150, 620, 300, 55);
		add(help);

		JButton save = Ui.button("Save", Color.GREEN.darker(), 35, e -> save());
		save.setBounds(GameWindow.WIDTH - 220, 620, 200, 55);
		add(save);
	}

	private void select(Difficulty difficulty) {
		selected = difficulty;
		for (Map.Entry<Difficulty, JButton> entry : buttons.entrySet()) {
			String label = entry.getKey().label;
			entry.getValue().setText(entry.getKey() == selected ? "> " + label + " <" : label);
		}
		info.setText(Ui.wrap(difficulty.label + " - " + difficulty.description, INFO_WIDTH));
	}

	private void save() {
		state.setDifficulty(selected);
		try {
			state.saveSettings(GameState.defaultSettingsFile());
		} catch (IOException e) {
			info.setText(Ui.wrap("Could not save settings: " + e.getMessage(), INFO_WIDTH));
			return;
		}
		window.showMenu();
	}

	@Override
	public void onShow() {
		select(state.getDifficulty());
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
