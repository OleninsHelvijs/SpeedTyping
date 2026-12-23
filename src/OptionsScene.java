import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Difficulty, full screen or window, resetting progress, and how to play. Changes apply straight away. */
final class OptionsScene extends Scene {
	private static final String HOW_TO_PLAY = "How to play: type the character in the highlighted box and the runner"
			+ " moves on. Capitals and symbols need Shift. Esc goes back, F11 full screen, F9 sound.";

	private final Map<Difficulty, Button> difficultyButtons = new EnumMap<>(Difficulty.class);
	private final Button display;
	private final Button soundToggle;
	private final Button quieter;
	private final Button louder;
	private final Button reset;
	private Scenery scenery;
	private Theme theme = Theme.MEADOW;
	private double resetArmedUntil = -1;
	private double resetDoneUntil = -1;

	OptionsScene(GameWindow window, GameState state) {
		super(window, state);
		for (Difficulty d : Difficulty.values()) {
			Button button = new Button(d.label, null, () -> state.setDifficulty(d));
			difficultyButtons.put(d, button);
			buttons.add(button);
		}
		display = new Button("", "F11", window::toggleFullscreen);
		buttons.add(display);
		soundToggle = new Button("", "F9", () -> state.setSoundOn(!state.isSoundOn()));
		buttons.add(soundToggle);
		quieter = new Button("-", null, () -> changeVolume(-1));
		buttons.add(quieter);
		louder = new Button("+", null, () -> changeVolume(1));
		buttons.add(louder);
		reset = new Button("Reset progress", null, this::resetPressed);
		buttons.add(reset);
		buttons.add(new Button("Back", "Esc", window::showMenu));
		scenery = new Scenery(theme, 77);
	}

	@Override
	void onShow() {
		theme = LevelDefinition.get(state.nextLevel()).theme;
		scenery = new Scenery(theme, 77);
		focus = state.getDifficulty().ordinal();
		resetArmedUntil = -1;
		resetDoneUntil = -1;
	}

	/** Changing the volume also turns the sound on, so + always does something you can hear. */
	private void changeVolume(int delta) {
		state.setVolume(state.getVolume() + delta);
		state.setSoundOn(state.getVolume() > 0);
	}

	@Override
	Theme ambience() {
		return theme;
	}

	/** Reset needs two clicks, so it cannot happen by accident. */
	private void resetPressed() {
		if (time < resetArmedUntil) {
			state.resetProgress();
			resetArmedUntil = -1;
			resetDoneUntil = time + 2.5;
		} else {
			resetArmedUntil = time + 3;
		}
	}

	@Override
	boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			window.showMenu();
			return true;
		}
		return navigateButtons(e);
	}

	@Override
	void paint(Graphics2D g, double w, double h) {
		for (Map.Entry<Difficulty, Button> entry : difficultyButtons.entrySet()) {
			entry.getValue().selected = entry.getKey() == state.getDifficulty();
		}
		display.label = window.isFullscreen() ? "Full screen" : "Window";
		reset.label = time < resetArmedUntil ? "Click again to reset" : time < resetDoneUntil ? "Progress reset" : "Reset progress";

		scenery.draw(g, w, h, Math.round(h * 0.8), time * 40, time);

		double pw = Math.min(1040, w - 60);
		double ph = 600;
		double px = w / 2 - pw / 2;
		double py = Math.max(20, h / 2 - ph / 2);
		Draw.panel(g, px, py, pw, ph, 40, Draw.CHIP);
		double left = px + 44;
		double inner = pw - 88;

		g.setFont(Draw.heavy(44));
		g.setColor(Color.WHITE);
		g.drawString("Options", (float) left, (float) (py + 66));

		label(g, "Difficulty", left, py + 116);
		double bw = (inner - 2 * 20) / 3;
		int i = 0;
		for (Button button : difficultyButtons.values()) {
			button.place(left + i * (bw + 20), py + 132, bw, 58);
			i++;
		}
		g.setFont(Draw.text(21));
		g.setColor(new Color(235, 238, 245));
		List<String> lines = Draw.wrap(g, state.getDifficulty().description, inner);
		for (int k = 0; k < lines.size() && k < 3; k++) {
			g.drawString(lines.get(k), (float) left, (float) (py + 224 + k * 28));
		}

		label(g, "Display", left, py + 324);
		display.place(left, py + 340, 300, 56);

		double soundX = left + 340;
		label(g, "Background sound", soundX, py + 324);
		soundToggle.label = state.isSoundOn() ? "On" : "Off";
		soundToggle.selected = state.isSoundOn();
		soundToggle.place(soundX, py + 340, 150, 56);
		quieter.place(soundX + 170, py + 340, 56, 56);
		louder.place(soundX + 450, py + 340, 56, 56);
		drawVolume(g, soundX + 240, py + 340, 196, 56);
		if (!window.isSoundAvailable()) {
			note(g, "(no sound device found)", soundX + 220, py + 324);
		}

		label(g, "Progress", left, py + 430);
		reset.place(left, py + 446, 300, 56);
		note(g, "Level " + state.nextLevel() + " of " + GameState.LEVEL_COUNT + ",  score " + state.totalScore()
				+ ",  " + state.totalStars() + " stars", left + 324, py + 482);

		Button back = buttons.get(buttons.size() - 1);
		back.place(left, py + ph - 76, 190, 54);
		g.setFont(Draw.text(18));
		g.setColor(new Color(215, 220, 230));
		List<String> help = Draw.wrap(g, HOW_TO_PLAY, inner - 220);
		for (int k = 0; k < help.size() && k < 2; k++) {
			g.drawString(help.get(k), (float) (left + 220), (float) (py + ph - 54 + k * 24));
		}
		drawButtons(g, theme.accent);
	}

	/** One bar per volume step, lit up to the current volume. */
	private void drawVolume(Graphics2D g, double x, double y, double w, double h) {
		int steps = GameState.MAX_VOLUME;
		double gap = 4;
		double barW = (w - gap * (steps - 1)) / steps;
		for (int i = 0; i < steps; i++) {
			double barH = h * (0.3 + 0.7 * (i + 1) / steps);
			boolean lit = state.isSoundOn() && i < state.getVolume();
			Draw.panel(g, x + i * (barW + gap), y + h - barH, barW, barH, 6,
					lit ? theme.accent : new Color(255, 255, 255, 60));
		}
	}

	private static void label(Graphics2D g, String text, double x, double y) {
		g.setFont(Draw.bold(24));
		g.setColor(new Color(255, 214, 110));
		g.drawString(text, (float) x, (float) y);
	}

	private static void note(Graphics2D g, String text, double x, double y) {
		g.setFont(Draw.text(20));
		g.setColor(new Color(225, 230, 240));
		g.drawString(text, (float) x, (float) y);
	}
}
