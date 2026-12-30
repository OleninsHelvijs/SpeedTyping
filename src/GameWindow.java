import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

/**
 * The one window of the game. It shows one Scene at a time, runs the animation
 * clock (about 60
 * frames a second) and scales everything to fit the screen.
 *
 * By default it fills the whole screen without a border ("borderless full
 * screen"), so the game
 * fits any monitor. F11 or Alt+Enter switches between full screen and a normal
 * window; F9 turns the
 * background sound on or off.
 */
class GameWindow extends JFrame {
	private static final long serialVersionUID = 1L;

	/** Screens are designed for this size and scaled up or down to fit. */
	static final double BASE_WIDTH = 1280;
	static final double BASE_HEIGHT = 720;

	private final transient GameState state;
	private final View view = new View();
	private final transient MenuScene menu;
	private final transient OptionsScene options;
	private final transient LevelSelectScene levelSelect;
	private final transient StatsScene stats;
	private final transient TrophiesScene trophies;
	private final transient WardrobeScene wardrobe;
	/** Trophy banners on screen: {seconds shown, achievement ordinal}. */
	private final transient List<double[]> toasts = new ArrayList<>();
	private transient Scene current;
	private transient LevelScene currentLevel;
	private final transient Sound sound = new Sound();
	private final Timer frameTimer = new Timer(15, e -> frame());
	private long lastFrame;
	private boolean fullscreen;
	private boolean switchingDisplayMode;
	private Rectangle windowedBounds;
	private final transient Set<Integer> pauseKeysDown = new HashSet<>();

	/**
	 * Sends every key press in this window to the current screen, whatever has
	 * keyboard focus.
	 */
	private final transient KeyEventDispatcher keyDispatcher = e -> isActive() && handleKey(e);

	/**
	 * The drawing surface. Paints the current screen, scaled to the window size.
	 */
	private final class View extends JPanel {
		private static final long serialVersionUID = 1L;

		View() {
			setBackground(Color.BLACK);
			setPreferredSize(new Dimension((int) BASE_WIDTH, (int) BASE_HEIGHT));
			MouseAdapter mouse = new MouseAdapter() {
				@Override
				public void mouseMoved(MouseEvent e) {
					double scale = scale(getWidth(), getHeight());
					boolean clickable = current != null && current.mouseMoved(e.getX() / scale, e.getY() / scale);
					setCursor(Cursor.getPredefinedCursor(clickable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
				}

				@Override
				public void mousePressed(MouseEvent e) {
					if (e.getButton() == MouseEvent.BUTTON1 && current != null) {
						double scale = scale(getWidth(), getHeight());
						current.mousePressed(e.getX() / scale, e.getY() / scale);
					}
				}

				@Override
				public void mouseWheelMoved(MouseWheelEvent e) {
					if (current != null) {
						current.mouseWheel(e.getWheelRotation());
					}
				}
			};
			addMouseListener(mouse);
			addMouseMotionListener(mouse);
			addMouseWheelListener(mouse);
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			Graphics2D g2 = (Graphics2D) g.create();
			try {
				render(g2, getWidth(), getHeight());
			} finally {
				g2.dispose();
			}
		}
	}

	GameWindow(GameState state) {
		super("Speed Typing");
		this.state = state;
		menu = new MenuScene(this, state);
		options = new OptionsScene(this, state);
		levelSelect = new LevelSelectScene(this, state);
		stats = new StatsScene(this, state);
		trophies = new TrophiesScene(this, state);
		wardrobe = new WardrobeScene(this, state);
		Draw.setHighContrast(state.isHighContrast());

		setContentPane(view);
		setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		setIconImage(icon());
		setMinimumSize(new Dimension(640, 400));
		applyDisplayMode(state.isFullscreen());
		addWindowFocusListener(new WindowAdapter() {
			@Override
			public void windowLostFocus(WindowEvent e) {
				pauseKeysDown.clear();
				if (currentLevel != null && !switchingDisplayMode) {
					currentLevel.pause();
				}
			}
		});
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyDispatcher);
		showMenu();
		frameTimer.start();
	}

	static double scale(double width, double height) {
		return Math.min(width / BASE_WIDTH, height / BASE_HEIGHT);
	}

	/** Draws the current screen into g, which is width x height real pixels. */
	void render(Graphics2D g, int width, int height) {
		double scale = scale(width, height);
		if (current == null || scale <= 0) {
			return;
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.scale(scale, scale);
		Draw.setHighContrast(state.isHighContrast());
		current.paint(g, width / scale, height / scale);
		drawToasts(g, width / scale, height / scale);
	}

	private void frame() {
		long now = System.nanoTime();
		double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1e9);
		lastFrame = now;
		tick(dt);
		if (current != null) {
			sound.play(current.ambience());
		}
		sound.setVolume(state.isSoundOn(), state.isEffectsOn(), state.getVolume());
		view.repaint();
	}

	/** Moves the current screen and the trophy banners on by dt seconds. */
	private void tick(double dt) {
		if (current != null) {
			current.update(dt);
		}
		// Trophy banners show one at a time.
		if (!toasts.isEmpty()) {
			double[] toast = toasts.get(0);
			toast[0] += dt;
			if (toast[0] > TOAST_SECONDS) {
				toasts.remove(0);
			}
		}
	}

	// ---- Sound effects and trophy banners
	// ------------------------------------------------------

	private static final double TOAST_SECONDS = 3.2;

	void sfx(Sfx kind) {
		sfx(kind, 1);
	}

	void sfx(Sfx kind, double pitch) {
		sound.effect(kind, pitch);
	}

	/** Pops up a banner for a trophy just won. */
	void announce(Achievement achievement) {
		toasts.add(new double[] { 0, achievement.ordinal() });
		sfx(Sfx.FANFARE, 1.5);
	}

	/**
	 * The banner slides up at the bottom of the screen, below the results panel,
	 * and slides away again.
	 */
	private void drawToasts(Graphics2D g, double w, double h) {
		if (toasts.isEmpty()) {
			return;
		}
		double[] toast = toasts.get(0);
		double t = toast[0];
		double in = 1 - Math.pow(1 - Math.min(1, t / 0.3), 3);
		double out = Math.max(0, (t - (TOAST_SECONDS - 0.3)) / 0.3);
		double shown = in - out;
		if (shown <= 0) {
			return;
		}
		Achievement a = Achievement.values()[(int) toast[1]];
		double bh = 84;
		g.setFont(Draw.text(17));
		double bw = Math.max(460, Math.max(Draw.width(g, a.description), Draw.width(g, a.title) * 1.6) + 130);
		double x = w / 2 - bw / 2;
		double y = h - (bh + 18) * shown;
		Draw.panel(g, x + 3, y + 6, bw, bh, 30, new Color(0, 0, 0, 80));
		Draw.panel(g, x, y, bw, bh, 30, new Color(24, 22, 40, 240));
		Draw.outline(g, x, y, bw, bh, 30, Draw.GOLD, 3f);
		Draw.trophy(g, x + 48, y + bh / 2, 48, Draw.GOLD, new Color(150, 100, 0));
		g.setFont(Draw.bold(16));
		g.setColor(Draw.GOLD);
		String more = toasts.size() > 1 ? "   +" + (toasts.size() - 1) + " more" : "";
		g.drawString("TROPHY WON" + more, (float) (x + 92), (float) (y + 26));
		g.setFont(Draw.heavy(24));
		g.setColor(Color.WHITE);
		g.drawString(a.title, (float) (x + 92), (float) (y + 54));
		g.setFont(Draw.text(17));
		g.setColor(new Color(215, 220, 232));
		g.drawString(a.description, (float) (x + 92), (float) (y + 75));
	}

	// ---- Screens
	// -------------------------------------------------------------------------------

	void showMenu() {
		switchTo(menu);
	}

	void showOptions() {
		switchTo(options);
	}

	void showLevelSelect() {
		switchTo(levelSelect);
	}

	void showStats() {
		switchTo(stats);
	}

	void showTrophies() {
		switchTo(trophies);
	}

	void showWardrobe() {
		switchTo(wardrobe);
	}

	void startLevel(int number) {
		LevelScene level = new LevelScene(this, state, LevelDefinition.get(number));
		currentLevel = level;
		switchTo(level);
	}

	private void switchTo(Scene scene) {
		if (current != null) {
			current.onHide();
		}
		current = scene;
		if (!(scene instanceof LevelScene)) {
			currentLevel = null;
		}
		scene.onShow();
		view.repaint();
	}

	void quit() {
		shutdown();
		System.exit(0);
	}

	/** Stops the clock and the sound, and closes the window. */
	void shutdown() {
		if (current != null) {
			current.onHide();
		}
		state.saveNow();
		frameTimer.stop();
		sound.close();
		KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyDispatcher);
		dispose();
	}

	// ---- Full screen
	// ---------------------------------------------------------------------------

	boolean isFullscreen() {
		return fullscreen;
	}

	void toggleFullscreen() {
		applyDisplayMode(!fullscreen);
	}

	/**
	 * Switches between borderless full screen and a normal window. The window
	 * border can only be
	 * added or removed while the window is closed, so it is closed and shown again.
	 */
	// 2. applyDisplayMode me update:
	private void applyDisplayMode(boolean full) {
		boolean wasVisible = isVisible();
		switchingDisplayMode = true;
		try {
			if (isDisplayable()) {
				if (!fullscreen) {
					windowedBounds = getBounds();
				}
				dispose();
			}
			fullscreen = full;
			state.setFullscreen(full);
			setUndecorated(full);
			Rectangle screen = screenBounds();
			if (full) {
				setResizable(false);
				setBounds(screen);
			} else {
				setResizable(true);
				if (windowedBounds != null) {
					setBounds(windowedBounds);
				} else {
					double fit = Math.min(1,
							Math.min(screen.width * 0.9 / BASE_WIDTH, screen.height * 0.85 / BASE_HEIGHT));
					view.setPreferredSize(new Dimension((int) (BASE_WIDTH * fit), (int) (BASE_HEIGHT * fit)));
					pack();
					setLocationRelativeTo(null);
				}
			}
			if (wasVisible) {
				setVisible(true);
				toFront();
			}
		} finally {
			SwingUtilities.invokeLater(() -> switchingDisplayMode = false);
		}
	}

	private Rectangle screenBounds() {
		GraphicsConfiguration gc = getGraphicsConfiguration();
		if (gc == null) {
			gc = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
		}
		return gc.getBounds();
	}

	/** False when the computer has no sound device the game could open. */
	boolean isSoundAvailable() {
		return sound.isAvailable();
	}

	// ---- Keys
	// ----------------------------------------------------------------------------------

	boolean handleKey(KeyEvent e) {
		if (current == null) {
			return false;
		}
		int code = e.getKeyCode();
		if (e.getID() == KeyEvent.KEY_RELEASED) {
			pauseKeysDown.remove(code);
		}
		if (e.getID() == KeyEvent.KEY_PRESSED) {
			// A held key must not keep toggling pause or repeat a menu choice.
			if (pauseKeysDown.contains(code)) {
				return true;
			}
			if (currentLevel != null && !currentLevel.isFinished() && (code == KeyEvent.VK_ESCAPE
					|| currentLevel.isPaused() && (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER))) {
				pauseKeysDown.add(code);
			}
			boolean altEnter = e.getKeyCode() == KeyEvent.VK_ENTER
					&& (e.getModifiersEx() & InputEvent.ALT_DOWN_MASK) != 0;
			if (e.getKeyCode() == KeyEvent.VK_F11 || altEnter) {
				toggleFullscreen();
				return true;
			}
			if (e.getKeyCode() == KeyEvent.VK_F9) {
				boolean on = !(state.isSoundOn() || state.isEffectsOn());
				state.setSoundOn(on);
				state.setEffectsOn(on);
				return true;
			}
			return current.keyPressed(e);
		}
		if (e.getID() == KeyEvent.KEY_TYPED) {
			// Space also sends a typed character after activating Resume or Restart.
			if (e.getKeyChar() == ' ' && pauseKeysDown.contains(KeyEvent.VK_SPACE)) {
				return true;
			}
			return current.keyTyped(e.getKeyChar());
		}
		return false;
	}

	/** A small running man for the taskbar and title bar. */
	private static BufferedImage icon() {
		BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(Theme.MEADOW.accent);
		g.fill(new Ellipse2D.Double(1, 1, 62, 62));
		Stickman.draw(g, 32, 58, 0.55, 0.9, 0, 0, true);
		g.dispose();
		return image;
	}

	// ---- Used by the automated tests
	// -----------------------------------------------------------

	/** Simulates a key press. */
	void pressKey(int keyCode) {
		handleKey(new KeyEvent(view, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, keyCode,
				KeyEvent.CHAR_UNDEFINED));
		handleKey(new KeyEvent(view, KeyEvent.KEY_RELEASED, System.currentTimeMillis(), 0, keyCode,
				KeyEvent.CHAR_UNDEFINED));
	}

	/** Simulates typing a character. */
	void typeChar(char c) {
		handleKey(new KeyEvent(view, KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, KeyEvent.VK_UNDEFINED, c));
	}

	/** Moves the game clock on by the given number of seconds, without waiting. */
	void advance(double seconds) {
		for (double t = 0; t < seconds; t += 0.02) {
			tick(0.02);
		}
	}

	int toastsShowing() {
		return toasts.size();
	}

	/** Draws the current screen as it would look on a monitor of the given size. */
	BufferedImage screenshot(int width, int height) {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		render(g, width, height);
		g.dispose();
		return image;
	}

	Scene currentScreen() {
		return current;
	}

	LevelScene currentLevel() {
		return currentLevel;
	}
}
