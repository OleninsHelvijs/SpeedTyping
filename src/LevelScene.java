import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Random;

/**
 * Plays one level. The characters to type stand in a row along the track; type the highlighted
 * one and the runner sprints to the next. The view scrolls with the runner, so a level can be any
 * length. All 100 levels use this class; what differs is the LevelDefinition.
 */
final class LevelScene extends Scene {
	enum Outcome { COMPLETE, TIME_UP, GAME_OVER }

	/** Distance between two characters on the track. */
	static final double SPACING = 132;
	private static final double TILE = 98;
	private static final double SHAKE_SECONDS = 0.35;
	/** Result keys are ignored this long after a level ends, so fast typists do not skip the results by accident. */
	private static final double RESULT_KEY_DELAY = 0.35;
	private static final Random RANDOM = new Random();

	private final LevelDefinition level;
	private final List<Character> keys;
	private final Scenery scenery;

	private int position;
	private int points;
	private int mistakes;
	private boolean started;
	private boolean finished;
	private Outcome outcome;
	private double secondsLeft;
	private double elapsed;
	private int earned;
	private int stars;
	private int previousBest;
	private double finishedAt;

	private double runnerX;
	private double phase;
	private double lift;
	private double tilt;
	private double shake;

	LevelScene(GameWindow window, GameState state, LevelDefinition level) {
		super(window, state);
		this.level = level;
		this.keys = level.generateKeys(RANDOM);
		this.scenery = new Scenery(level.theme, RANDOM.nextLong());
		this.secondsLeft = level.expertSeconds;
	}

	static double keyX(int index) {
		return index * SPACING;
	}

	private double finishX() {
		return keyX(keys.size()) + 20;
	}

	// ---- Input ---------------------------------------------------------------------------------

	@Override
	boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			window.showLevelSelect();
			return true;
		}
		if (!finished || time - finishedAt < RESULT_KEY_DELAY) {
			return true;
		}
		if (e.getKeyCode() == KeyEvent.VK_R && outcome != Outcome.GAME_OVER) {
			retry();
			return true;
		}
		return navigateButtons(e);
	}

	/**
	 * Compares the character typed (not the physical key), so capitals and symbols work on any
	 * keyboard layout. Shift, Ctrl and Alt on their own type nothing, so they are never mistakes.
	 */
	@Override
	boolean keyTyped(char c) {
		if (finished || c < ' ' || c == 127 || c == KeyEvent.CHAR_UNDEFINED) {
			return true;
		}
		if (c == keys.get(position)) {
			correctKey();
		} else {
			wrongKey();
		}
		return true;
	}

	private void correctKey() {
		started = true;
		position++;
		points++;
		if (position == keys.size()) {
			complete();
		}
	}

	private void wrongKey() {
		points--;
		mistakes++;
		shake = SHAKE_SECONDS;
		loseLife(false);
	}

	/** Takes a life if the difficulty uses lives. Ends the level when that was the last one, or when time ran out. */
	private void loseLife(boolean timeUp) {
		if (state.loseLife()) {
			finish(Outcome.GAME_OVER);
		} else if (timeUp) {
			finish(Outcome.TIME_UP);
		}
	}

	private void complete() {
		earned = Math.max(points, 0);
		stars = mistakes == 0 ? 3 : mistakes <= 2 ? 2 : 1;
		previousBest = state.bestScore(level.number);
		state.completeLevel(level.number, earned, stars);
		finish(Outcome.COMPLETE);
	}

	private void finish(Outcome result) {
		finished = true;
		outcome = result;
		finishedAt = time;
		buttons.clear();
		switch (result) {
		case COMPLETE:
			if (level.number < GameState.LEVEL_COUNT) {
				buttons.add(new Button("Next level", "Enter", () -> window.startLevel(level.number + 1)));
			}
			buttons.add(new Button("Retry", "R", this::retry));
			break;
		case TIME_UP:
			buttons.add(new Button("Retry", "Enter", this::retry));
			break;
		default:
			buttons.add(new Button("Restart world", "Enter", () -> window.startLevel(state.nextLevel())));
			break;
		}
		buttons.add(new Button("Levels", "Esc", window::showLevelSelect));
		focus = 0;
	}

	private void retry() {
		window.startLevel(level.number);
	}

	// ---- Animation -----------------------------------------------------------------------------

	@Override
	void update(double dt) {
		super.update(dt);
		if (started && !finished) {
			elapsed += dt;
			if (state.getDifficulty().timed) {
				secondsLeft -= dt;
				if (secondsLeft <= 0) {
					secondsLeft = 0;
					loseLife(true);
				}
			}
		}

		double target = outcome == Outcome.COMPLETE ? finishX() : keyX(Math.min(position, keys.size() - 1));
		double gap = target - runnerX;
		if (Math.abs(gap) > 0.5) {
			// Sprint: cover a share of the gap each frame, at least 260 px/s, so fast typists never leave the runner behind.
			double step = Math.max(260 * dt, Math.abs(gap) * Math.min(1, dt * 7));
			runnerX += Math.signum(gap) * Math.min(step, Math.abs(gap));
			phase += dt * 17;
		} else {
			runnerX = target;
			if (!finished) {
				phase += dt * 8; // jogs on the spot while waiting for the next key
			}
		}
		lift = outcome == Outcome.COMPLETE && Math.abs(gap) <= 0.5 ? Math.abs(Math.sin((time - finishedAt) * 7)) * 24 : 0;
		if (finished && outcome != Outcome.COMPLETE) {
			tilt = Math.min(1.45, tilt + dt * 5); // trips over
		}
		shake = Math.max(0, shake - dt);
	}

	@Override
	Theme ambience() {
		return level.theme;
	}

	// ---- Drawing -------------------------------------------------------------------------------

	@Override
	void paint(Graphics2D g, double w, double h) {
		double groundY = Math.round(h * 0.74);
		double camera = runnerX - w * 0.3;
		scenery.draw(g, w, h, groundY, camera, time);
		drawTrack(g, w, groundY, camera);
		drawTiles(g, w, groundY, camera);
		Stickman.draw(g, runnerX - camera, groundY, 1.4, phase, lift, tilt, level.theme.dark);
		drawHud(g, w, h);
		if (shake > 0) {
			g.setColor(Draw.alpha(Draw.RED, (int) (170 * shake / SHAKE_SECONDS)));
			g.setStroke(new BasicStroke(28f));
			g.draw(new Rectangle2D.Double(0, 0, w, h));
		}
		if (finished) {
			drawResults(g, w, h);
		}
	}

	private void drawTrack(Graphics2D g, double w, double groundY, double camera) {
		for (int i = 0; i < keys.size(); i++) {
			double x = keyX(i) - camera;
			if (x > -40 && x < w + 40) {
				g.setColor(i < position ? Draw.GREEN : new Color(255, 255, 255, 170));
				g.fill(new RoundRectangle2D.Double(x - 14, groundY + 14, 28, 8, 8, 8));
			}
		}
		// Chequered finish flag.
		double fx = keyX(keys.size()) + 70 - camera;
		if (fx > -60 && fx < w + 60) {
			g.setColor(new Color(60, 60, 72));
			g.fill(new Rectangle2D.Double(fx - 3, groundY - 160, 6, 162));
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 4; col++) {
					g.setColor((row + col) % 2 == 0 ? Color.WHITE : Color.BLACK);
					g.fill(new Rectangle2D.Double(fx + 3 + col * 13, groundY - 160 + row * 13, 13, 13));
				}
			}
		}
	}

	private void drawTiles(Graphics2D g, double w, double groundY, double camera) {
		double rowY = groundY - 268;
		for (int i = 0; i < keys.size(); i++) {
			double x = keyX(i) - camera;
			if (x < -120 || x > w + 120) {
				continue;
			}
			boolean done = i < position;
			boolean current = i == position && !finished;
			double size = current ? TILE * 1.22 + Math.sin(time * 6) * 3 : done ? TILE * 0.78 : TILE;
			double y = rowY + (current ? Math.sin(time * 4) * 5 : 0) + (done ? 16 : 0);
			if (current && shake > 0) {
				x += Math.sin(time * 70) * 9 * shake / SHAKE_SECONDS;
			}
			double left = x - size / 2;
			double top = y - size / 2;
			Draw.panel(g, left + 3, top + 7, size, size, 22, new Color(0, 0, 0, 65));
			Draw.panel(g, left, top, size, size, 22, done ? Draw.GREEN : current ? Color.WHITE : Draw.SOFT_WHITE);
			if (current) {
				Draw.outline(g, left, top, size, size, 22, shake > 0 ? Draw.RED : level.theme.accent, 5f);
				// A pointer from the tile down to the runner.
				Path2D pointer = new Path2D.Double();
				pointer.moveTo(x - 12, top + size + 10);
				pointer.lineTo(x + 12, top + size + 10);
				pointer.lineTo(x, top + size + 24);
				pointer.closePath();
				g.setColor(level.theme.accent);
				g.fill(pointer);
				if (LevelDefinition.needsShift(keys.get(i))) {
					g.setFont(Draw.bold(18));
					double sw = Draw.width(g, "Shift") + 20;
					Draw.panel(g, x - sw / 2, top - 38, sw, 28, 14, Draw.CHIP);
					g.setColor(Color.WHITE);
					Draw.middle(g, "Shift", x, top - 24);
				}
			}
			g.setColor(done ? Color.WHITE : Draw.INK);
			g.setFont(Draw.mono(size * 0.64));
			Draw.middle(g, String.valueOf(keys.get(i)), x, y);
		}
	}

	private void drawHud(Graphics2D g, double w, double h) {
		Theme theme = level.theme;
		// Progress along the top edge.
		g.setColor(new Color(0, 0, 0, 90));
		g.fill(new Rectangle2D.Double(0, 0, w, 8));
		g.setColor(theme.accent);
		g.fill(new Rectangle2D.Double(0, 0, w * position / keys.size(), 8));

		// Left: which level, and lives.
		boolean lives = state.getDifficulty().usesLives;
		Draw.panel(g, 24, 24, 380, lives ? 134 : 92, 30, Draw.CHIP);
		g.setFont(Draw.bold(26));
		g.setColor(Color.WHITE);
		g.drawString("World " + level.world + "  \u00b7  Level " + level.number, 46f, 60f);
		g.setFont(Draw.text(20));
		g.setColor(new Color(220, 225, 235));
		g.drawString(level.worldName + "  \u00b7  " + keys.size() + " characters", 46f, 92f);
		if (lives) {
			int left = outcome == Outcome.GAME_OVER ? 0 : state.getLives();
			for (int i = 0; i < GameState.MAX_LIVES; i++) {
				Draw.heart(g, 62 + i * 42, 128, 34, i < left);
			}
		}

		// Middle: the clock on Expert.
		if (state.getDifficulty().timed) {
			double cw = 240;
			Draw.panel(g, w / 2 - cw / 2, 24, cw, 92, 30, Draw.CHIP);
			int seconds = (int) Math.ceil(secondsLeft);
			boolean hurry = started && seconds <= 10 && !finished;
			g.setFont(Draw.mono(46));
			g.setColor(hurry && Math.sin(time * 10) > 0 ? new Color(255, 90, 90) : Color.WHITE);
			Draw.centered(g, String.format("%d:%02d", seconds / 60, seconds % 60), w / 2, 76);
			g.setFont(Draw.text(17));
			g.setColor(new Color(220, 225, 235));
			Draw.centered(g, started ? "time left" : "starts with your first key", w / 2, 104);
		}

		// Right: points and progress.
		double rw = 230;
		Draw.panel(g, w - 24 - rw, 24, rw, 92, 30, Draw.CHIP);
		g.setFont(Draw.text(18));
		g.setColor(new Color(220, 225, 235));
		g.drawString("Points", (float) (w - rw), 54f);
		g.drawString(position + " / " + keys.size(), (float) (w - rw + 110), 54f);
		g.setFont(Draw.heavy(36));
		g.setColor(Color.WHITE);
		g.drawString(String.valueOf(points), (float) (w - rw), 100f);

		// Bottom: a hint until the first key.
		if (!started && !finished) {
			String hint = "Type the character in the highlighted box   \u00b7   Esc: back to levels";
			g.setFont(Draw.bold(22));
			double hw = Draw.width(g, hint) + 50;
			Draw.panel(g, w / 2 - hw / 2, h - 86, hw, 52, 26, Draw.CHIP);
			g.setColor(Color.WHITE);
			Draw.middle(g, hint, w / 2, h - 60);
		}
	}

	private void drawResults(Graphics2D g, double w, double h) {
		double t = Math.min(1, (time - finishedAt) / 0.35);
		g.setColor(new Color(0, 0, 0, (int) (110 * t)));
		g.fill(new Rectangle2D.Double(0, 0, w, h));

		boolean complete = outcome == Outcome.COMPLETE;
		double bw = 240;
		double gap = 18;
		double total = buttons.size() * bw + (buttons.size() - 1) * gap;
		double pw = Math.max(680, total + 80);
		double ph = complete ? 430 : 330;
		double px = w / 2 - pw / 2;
		double py = h * 0.47 - ph / 2 + (1 - t) * 40;
		Draw.panel(g, px, py, pw, ph, 40, new Color(14, 18, 34, 225));
		Draw.outline(g, px, py, pw, ph, 40, Draw.alpha(level.theme.accent, 200), 3f);

		String title = complete ? (level.number == GameState.LEVEL_COUNT ? "You beat the game!" : "Level complete!")
				: outcome == Outcome.TIME_UP ? "Time's up!" : "Out of lives";
		g.setFont(Draw.heavy(46));
		g.setColor(Color.WHITE);
		Draw.centered(g, title, w / 2, py + 72);

		double lineY = py + 130;
		if (complete) {
			for (int k = 0; k < GameState.MAX_STARS; k++) {
				double appear = (time - finishedAt - 0.3 - k * 0.18) / 0.2;
				if (appear > 0) {
					double pop = Math.min(1, appear) * (1 + 0.25 * Math.max(0, 1 - Math.abs(appear - 1)));
					Draw.star(g, w / 2 + (k - 1) * 92, py + 140, 36 * pop, k < stars);
				}
			}
			lineY = py + 222;
			int accuracy = (int) Math.round(100.0 * position / (position + mistakes));
			int perMinute = elapsed > 0.2 ? (int) Math.round(position * 60 / elapsed) : 0;
			String best = earned > previousBest && previousBest > 0 ? "   \u00b7   new best!" : "";
			line(g, "Score " + earned + best, w / 2, lineY, true);
			line(g, "Accuracy " + accuracy + "%   \u00b7   " + perMinute + " characters a minute", w / 2, lineY + 36, false);
			lineY += 36;
		} else if (outcome == Outcome.TIME_UP) {
			line(g, "You lost a life. " + state.getLives() + " left.", w / 2, lineY, true);
			line(g, "Try to keep a steady pace.", w / 2, lineY + 36, false);
		} else {
			line(g, "Back to the start of world " + GameState.worldOf(state.nextLevel()) + ".", w / 2, lineY, true);
			line(g, "Earlier worlds stay unlocked.", w / 2, lineY + 36, false);
		}

		for (int i = 0; i < buttons.size(); i++) {
			buttons.get(i).place(w / 2 - total / 2 + i * (bw + gap), py + ph - 92, bw, 58);
		}
		drawButtons(g, level.theme.accent);
	}

	private static void line(Graphics2D g, String text, double cx, double y, boolean strong) {
		g.setFont(strong ? Draw.bold(26) : Draw.text(22));
		g.setColor(strong ? Color.WHITE : new Color(215, 220, 232));
		Draw.centered(g, text, cx, y);
	}

	// ---- Read by the automated tests -----------------------------------------------------------

	List<Character> keys() {
		return keys;
	}

	boolean isFinished() {
		return finished;
	}

	Outcome outcome() {
		return outcome;
	}

	int getPoints() {
		return points;
	}

	int position() {
		return position;
	}

	int number() {
		return level.number;
	}

	double runnerX() {
		return runnerX;
	}
}
