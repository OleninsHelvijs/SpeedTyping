import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyEvent;
import javax.swing.JButton;
import javax.swing.JLabel;

/** The start screen. */
class MenuPanel extends BackgroundPanel implements GameScreen {
	private static final long serialVersionUID = 1L;

	MenuPanel(GameWindow window) {
		super("Launcher_BG.jpg");

		JLabel title = Ui.centeredLabel("Speed Typing", Color.GREEN, Ui.font(Font.BOLD, 65));
		title.setBounds(0, 40, GameWindow.WIDTH, 80);
		add(title);

		int x = GameWindow.WIDTH / 2 - 125;
		JButton start = Ui.button("Start", Color.RED, 35, e -> window.showLevelSelect());
		start.setBounds(x, 220, 250, 55);
		add(start);

		JButton options = Ui.button("Options", Color.RED, 35, e -> window.showOptions());
		options.setBounds(x, 320, 250, 55);
		add(options);

		JButton quit = Ui.button("Quit", Color.RED, 35, e -> {
			window.dispose();
			System.exit(0);
		});
		quit.setBounds(x, 420, 250, 55);
		add(quit);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		return false;
	}
}
