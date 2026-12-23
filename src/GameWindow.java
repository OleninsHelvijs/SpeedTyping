import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/**
 * The one window of the game. Screens (menu, options, level select, a level) are swapped inside it,
 * instead of opening a new window for each screen.
 */
class GameWindow extends JFrame {
	private static final long serialVersionUID = 1L;

	static final int WIDTH = 1200;
	static final int HEIGHT = 720;

	private final transient GameState state;
	private final CardLayout cards = new CardLayout();
	private final JPanel root = new JPanel(cards);
	private final MenuPanel menu;
	private final OptionsPanel options;
	private final LevelSelectPanel levelSelect;
	private transient GameScreen current;
	private LevelPanel currentLevel;

	/**
	 * Sends every key press in this window to the current screen, whatever has keyboard focus.
	 * A KeyListener on the frame missed keys as soon as a button or label took focus.
	 */
	private final transient KeyEventDispatcher keyDispatcher =
			e -> isActive() && handleKey(e);

	GameWindow(GameState state) {
		super("Speed Typing\u2122");
		this.state = state;
		menu = new MenuPanel(this);
		options = new OptionsPanel(this, state);
		levelSelect = new LevelSelectPanel(this, state);
		root.add(menu, "menu");
		root.add(options, "options");
		root.add(levelSelect, "levels");
		root.setPreferredSize(new Dimension(WIDTH, HEIGHT));

		setContentPane(root);
		setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		setResizable(false);
		pack();
		setLocationRelativeTo(null);
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyDispatcher);
		showMenu();
	}

	void showMenu() {
		switchTo("menu", menu);
	}

	void showOptions() {
		switchTo("options", options);
	}

	void showLevelSelect() {
		switchTo("levels", levelSelect);
	}

	void startLevel(int number) {
		closeLevel();
		currentLevel = new LevelPanel(this, state, LevelDefinition.get(number));
		root.add(currentLevel, "level");
		switchTo("level", currentLevel);
	}

	private void switchTo(String name, GameScreen screen) {
		if (screen != currentLevel) {
			closeLevel();
		}
		current = screen;
		screen.onShow();
		cards.show(root, name);
		root.revalidate();
		root.repaint();
	}

	private void closeLevel() {
		if (currentLevel != null) {
			currentLevel.stop();
			root.remove(currentLevel);
			currentLevel = null;
		}
	}

	boolean handleKey(KeyEvent e) {
		if (current == null) {
			return false;
		}
		if (e.getID() == KeyEvent.KEY_PRESSED) {
			return current.keyPressed(e);
		}
		if (e.getID() == KeyEvent.KEY_TYPED) {
			return current.keyTyped(e.getKeyChar());
		}
		return false;
	}

	/** Simulates a key press; used by the automated tests. */
	void pressKey(int keyCode) {
		handleKey(new KeyEvent(root, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, keyCode,
				KeyEvent.CHAR_UNDEFINED));
	}

	/** Simulates typing a character; used by the automated tests. */
	void typeChar(char c) {
		handleKey(new KeyEvent(root, KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, KeyEvent.VK_UNDEFINED, c));
	}

	GameScreen currentScreen() {
		return current;
	}

	LevelPanel currentLevel() {
		return currentLevel;
	}

	@Override
	public void dispose() {
		closeLevel();
		KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyDispatcher);
		super.dispose();
	}
}
