import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * One screen of the game: the menu, options, level select or a level.
 *
 * Screens draw themselves in a virtual space at least 1280 x 720 units big. GameWindow scales
 * that space to fill the monitor, so the game looks the same on any screen size; on wider or
 * taller screens the space simply gets wider or taller, which is why paint gets the size.
 */
abstract class Scene {
	protected final GameWindow window;
	protected final GameState state;
	protected final List<Button> buttons = new ArrayList<>();
	/** The button chosen with the keyboard or mouse; -1 for none. */
	protected int focus = -1;
	/** Seconds since the screen was created; drives the animations. */
	protected double time;

	Scene(GameWindow window, GameState state) {
		this.window = window;
		this.state = state;
	}

	/** Called each time the screen is shown. */
	void onShow() {
	}

	/** Called when another screen takes over. */
	void onHide() {
	}

	/** The scenery of the world you are in: the backdrop for menus. */
	protected Theme currentTheme() {
		return LevelDefinition.get(state.nextLevel()).theme;
	}

	/** Moves the animations on by dt seconds. Called about 60 times a second. */
	void update(double dt) {
		time += dt;
	}

	abstract void paint(Graphics2D g, double width, double height);

	/** The world whose background sound should play on this screen. */
	abstract Theme ambience();

	/** Arrow keys, Tab, Enter and Space work the buttons. Return true if the key was used. */
	boolean keyPressed(KeyEvent e) {
		return navigateButtons(e);
	}

	/** Called for every character typed. Return true if it was used. */
	boolean keyTyped(char c) {
		return false;
	}

	/** Returns true when the mouse is over something clickable (the window then shows a hand cursor). */
	boolean mouseMoved(double x, double y) {
		for (int i = 0; i < buttons.size(); i++) {
			if (buttons.get(i).contains(x, y)) {
				if (focus != i) {
					window.sfx(Sfx.MOVE);
				}
				focus = i;
				return true;
			}
		}
		return false;
	}

	void mousePressed(double x, double y) {
		for (Button button : new ArrayList<>(buttons)) {
			if (button.contains(x, y)) {
				press(button);
				return;
			}
		}
	}

	/** Runs a button's action with a click sound. */
	protected void press(Button button) {
		window.sfx(Sfx.SELECT);
		button.action.run();
	}

	void mouseWheel(int rotation) {
	}

	protected boolean navigateButtons(KeyEvent e) {
		if (buttons.isEmpty()) {
			return false;
		}
		switch (e.getKeyCode()) {
		case KeyEvent.VK_UP:
		case KeyEvent.VK_LEFT:
			focus = focus <= 0 ? buttons.size() - 1 : focus - 1;
			window.sfx(Sfx.MOVE);
			return true;
		case KeyEvent.VK_DOWN:
		case KeyEvent.VK_RIGHT:
		case KeyEvent.VK_TAB:
			focus = (focus + 1) % buttons.size();
			window.sfx(Sfx.MOVE);
			return true;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_SPACE:
			if (focus >= 0 && focus < buttons.size()) {
				press(buttons.get(focus));
			}
			return true;
		default:
			return false;
		}
	}

	protected void drawButtons(Graphics2D g, Color accent) {
		for (int i = 0; i < buttons.size(); i++) {
			buttons.get(i).draw(g, i == focus, accent);
		}
	}
}
