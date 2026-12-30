import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Difficulty, keyboard layout, practice helpers, display, sound, accessibility and resetting
 * progress, in two columns. Changes apply straight away.
 */
final class OptionsScene extends Scene {
	private static final String HOW_TO_PLAY = "How to play: type the character in the highlighted box and the runner"
			+ " moves on. A hint above the box says when to hold Shift or AltGr. Esc pauses a level, F11 full screen, F9 sound.";
	private static final String[] TEXT_SIZES = { "Normal", "Large", "Extra large" };

	private final Map<Difficulty, Button> difficultyButtons = new EnumMap<>(Difficulty.class);
	private final Button layout;
	private final Button coach;
	private final Button ghost;
	private final Button display;
	private final Button soundToggle;
	private final Button quieter;
	private final Button louder;
	private final Button effects;
	private final Button contrast;
	private final Button textSize;
	private final Button reset;
	private final Button back;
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
		layout = add(new Button("", null, () -> state.setLayout(state.getLayout().next())));
		coach = add(new Button("", null, () -> state.setCoachOn(!state.isCoachOn())));
		ghost = add(new Button("", null, () -> state.setGhostOn(!state.isGhostOn())));
		display = add(new Button("", "F11", window::toggleFullscreen));
		soundToggle = add(new Button("", "F9", () -> state.setSoundOn(!state.isSoundOn())));
		quieter = add(new Button("-", null, () -> changeVolume(-1)));
		louder = add(new Button("+", null, () -> changeVolume(1)));
		effects = add(new Button("", null, () -> state.setEffectsOn(!state.isEffectsOn())));
		contrast = add(new Button("", null, () -> state.setHighContrast(!state.isHighContrast())));
		textSize = add(new Button("", null, () -> state.setTextSize((state.getTextSize() + 1) % GameState.TEXT_SIZES)));
		reset = add(new Button("Reset progress", null, this::resetPressed));
		back = add(new Button("Back", "Esc", window::showMenu));
		scenery = new Scenery(theme, 77);
	}

	private Button add(Button button) {
		buttons.add(button);
		return button;
	}

	@Override
	void onShow() {
		theme = currentTheme();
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

	private void updateLabels() {
		for (Map.Entry<Difficulty, Button> entry : difficultyButtons.entrySet()) {
			entry.getValue().selected = entry.getKey() == state.getDifficulty();
		}
		layout.label = state.getLayout().label;
		coach.label = "Coach: " + (state.isCoachOn() ? "on" : "off");
		coach.selected = state.isCoachOn();
		ghost.label = "Ghost: " + (state.isGhostOn() ? "on" : "off");
		ghost.selected = state.isGhostOn();
		display.label = window.isFullscreen() ? "Full screen" : "Window";
		soundToggle.label = state.isSoundOn() ? "On" : "Off";
		soundToggle.selected = state.isSoundOn();
		effects.label = state.isEffectsOn() ? "On" : "Off";
		effects.selected = state.isEffectsOn();
		contrast.label = "High contrast: " + (state.isHighContrast() ? "on" : "off");
		contrast.selected = state.isHighContrast();
		textSize.label = "Text: " + TEXT_SIZES[state.getTextSize()];
		reset.label = time < resetArmedUntil ? "Click again to reset" : time < resetDoneUntil ? "Progress reset" : "Reset progress";
	}

	@Override
	void paint(Graphics2D g, double w, double h) {
		updateLabels();
		scenery.draw(g, w, h, Math.round(h * 0.8), time * 40, time);

		double pw = Math.min(1200, w - 40);
		double ph = 660;
		double px = w / 2 - pw / 2;
		double py = Math.max(16, h / 2 - ph / 2);
		Draw.panel(g, px, py, pw, ph, 40, Draw.CHIP);
		double left = px + 40;
		double inner = pw - 80;
		double colW = (inner - 48) / 2;
		double right = left + colW + 48;

		g.setFont(Draw.heavy(40));
		g.setColor(Color.WHITE);
		g.drawString("Options", (float) left, (float) (py + 58));

		// Left column: how the game plays.
		label(g, "Difficulty", left, py + 104);
		double dw = (colW - 2 * 14) / 3;
		int i = 0;
		for (Button button : difficultyButtons.values()) {
			button.place(left + i * (dw + 14), py + 118, dw, 54);
			i++;
		}
		g.setFont(Draw.text(19));
		g.setColor(new Color(235, 238, 245));
		List<String> lines = Draw.wrap(g, state.getDifficulty().description, colW);
		for (int k = 0; k < lines.size() && k < 3; k++) {
			g.drawString(lines.get(k), (float) left, (float) (py + 198 + k * 26));
		}

		label(g, "Keyboard layout", left, py + 300);
		layout.place(left, py + 314, colW, 54);
		note(g, "Pick the layout you use in Windows. Levels practise its keys.", left, py + 394);

		label(g, "Practice", left, py + 440);
		double half = (colW - 14) / 2;
		coach.place(left, py + 454, half, 54);
		ghost.place(left + half + 14, py + 454, half, 54);
		note(g, "Coach: more of your weak keys. Ghost: race your best run.", left, py + 534);

		// Right column: how the game looks and sounds.
		label(g, "Display", right, py + 104);
		display.place(right, py + 118, 260, 54);

		label(g, "Background sound", right, py + 200);
		soundToggle.place(right, py + 214, 150, 54);
		quieter.place(right + 164, py + 214, 54, 54);
		louder.place(right + colW - 54, py + 214, 54, 54);
		drawVolume(g, right + 232, py + 214, colW - 232 - 68, 54);
		if (!window.isSoundAvailable()) {
			g.setFont(Draw.bold(22));
			note(g, "(no sound device found)", right + Draw.width(g, "Background sound") + 14, py + 200);
		}

		label(g, "Sound effects", right, py + 300);
		effects.place(right, py + 314, 150, 54);
		note(g, "Key ticks, jingles, the chaser's heartbeat", right + 168, py + 348);

		label(g, "Accessibility", right, py + 400);
		contrast.place(right, py + 414, half, 54);
		textSize.place(right + half + 14, py + 414, half, 54);

		label(g, "Progress", right, py + 500);
		reset.place(right, py + 514, 260, 54);
		note(g, "Level " + state.nextLevel() + " of " + GameState.LEVEL_COUNT + ",  " + state.totalStars() + " stars",
				right + 280, py + 548);

		back.place(left, py + ph - 70, 190, 52);
		g.setFont(Draw.text(17));
		g.setColor(new Color(215, 220, 230));
		List<String> help = Draw.wrap(g, HOW_TO_PLAY, inner - 220);
		for (int k = 0; k < help.size() && k < 2; k++) {
			g.drawString(help.get(k), (float) (left + 220), (float) (py + ph - 48 + k * 23));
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
			boolean lit = (state.isSoundOn() || state.isEffectsOn()) && i < state.getVolume();
			Draw.panel(g, x + i * (barW + gap), y + h - barH, barW, barH, 6,
					lit ? theme.accent : new Color(255, 255, 255, 60));
		}
	}

	private static void label(Graphics2D g, String text, double x, double y) {
		g.setFont(Draw.bold(22));
		g.setColor(new Color(255, 214, 110));
		g.drawString(text, (float) x, (float) y);
	}

	private static void note(Graphics2D g, String text, double x, double y) {
		g.setFont(Draw.text(18));
		g.setColor(new Color(225, 230, 240));
		g.drawString(text, (float) x, (float) y);
	}
}
