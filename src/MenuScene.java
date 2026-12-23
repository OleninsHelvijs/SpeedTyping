import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** The start screen: the runner sprints through every world's scenery, fading from one to the next. */
final class MenuScene extends Scene {
	private static final String TITLE = "SPEED TYPING";
	private static final double SECONDS_PER_THEME = 8;
	private static final double FADE_SECONDS = 1.5;
	private static final double RUN_SPEED = 260;

	private final Scenery[] sceneries = new Scenery[Theme.values().length];
	private int themeIndex;
	private double themeTime;
	private double camera;
	private double phase;
	/** Dust kicked up by the runner: {x, y, age}. */
	private final List<double[]> dust = new ArrayList<>();
	private double nextDust;

	MenuScene(GameWindow window, GameState state) {
		super(window, state);
		for (int i = 0; i < sceneries.length; i++) {
			sceneries[i] = new Scenery(Theme.values()[i], 7 + i);
		}
		buttons.add(new Button("Play", "Enter", window::showLevelSelect));
		buttons.add(new Button("Stats", null, window::showStats));
		buttons.add(new Button("Trophies", null, window::showTrophies));
		buttons.add(new Button("Wardrobe", null, window::showWardrobe));
		buttons.add(new Button("Options", null, window::showOptions));
		buttons.add(new Button("Quit", null, window::quit));
	}

	@Override
	void onShow() {
		focus = 0;
	}

	@Override
	void update(double dt) {
		super.update(dt);
		camera += dt * RUN_SPEED;
		phase += dt * 15;
		themeTime += dt;
		if (themeTime >= SECONDS_PER_THEME) {
			themeTime -= SECONDS_PER_THEME;
			themeIndex = (themeIndex + 1) % sceneries.length;
		}
		nextDust -= dt;
		if (nextDust <= 0) {
			nextDust = 0.12;
			dust.add(new double[] { 0, 0, 0 });
		}
		for (Iterator<double[]> it = dust.iterator(); it.hasNext();) {
			double[] d = it.next();
			d[2] += dt;
			d[0] -= dt * RUN_SPEED;
			d[1] -= dt * 30;
			if (d[2] > 0.7) {
				it.remove();
			}
		}
	}

	@Override
	boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			return true;
		}
		return navigateButtons(e);
	}

	/** Plays the sound of the world on screen; it switches halfway through the fade, like the colours. */
	@Override
	Theme ambience() {
		boolean nextHalf = themeTime > SECONDS_PER_THEME - FADE_SECONDS / 2;
		return Theme.values()[(themeIndex + (nextHalf ? 1 : 0)) % sceneries.length];
	}

	@Override
	void paint(Graphics2D g, double w, double h) {
		double groundY = Math.round(h * 0.8);
		Theme theme = Theme.values()[themeIndex];
		sceneries[themeIndex].draw(g, w, h, groundY, camera, time);
		double fadeStart = SECONDS_PER_THEME - FADE_SECONDS;
		if (themeTime > fadeStart) {
			int next = (themeIndex + 1) % sceneries.length;
			float amount = (float) Math.min(1, (themeTime - fadeStart) / FADE_SECONDS);
			Composite old = g.getComposite();
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, amount));
			sceneries[next].draw(g, w, h, groundY, camera, time);
			g.setComposite(old);
			if (amount > 0.5) {
				theme = Theme.values()[next];
			}
		}

		double runnerX = w * 0.14;
		for (double[] d : dust) {
			int a = (int) (110 * (1 - d[2] / 0.7));
			double r = 6 + d[2] * 16;
			g.setColor(Draw.alpha(theme.dark ? Color.WHITE : new Color(120, 100, 70), a));
			g.fill(new Ellipse2D.Double(runnerX - 20 + d[0] - r, groundY - 4 + d[1] - r, 2 * r, 2 * r));
		}
		Stickman.draw(g, runnerX, groundY, 2.0, phase, 0, 0, theme.dark, Stickman.Pose.RUN, time, state.getOutfit());

		drawTitle(g, w);
		// Play on its own row, then Stats, Trophies and Wardrobe, then Options and Quit.
		double top = h * 0.4;
		buttons.get(0).place(w / 2 - 190, top, 380, 70);
		double small = 230;
		double gap = 20;
		for (int i = 0; i < 3; i++) {
			buttons.get(1 + i).place(w / 2 - (3 * small + 2 * gap) / 2 + i * (small + gap), top + 88, small, 60);
		}
		for (int i = 0; i < 2; i++) {
			buttons.get(4 + i).place(w / 2 - (2 * small + gap) / 2 + i * (small + gap), top + 166, small, 60);
		}
		drawButtons(g, theme.accent);
		drawFooter(g, w, h);
	}

	/** The title, each letter bouncing a moment after the one before. */
	private void drawTitle(Graphics2D g, double w) {
		g.setFont(Draw.heavy(100));
		double x = w / 2 - Draw.width(g, TITLE) / 2;
		for (int i = 0; i < TITLE.length(); i++) {
			String letter = String.valueOf(TITLE.charAt(i));
			double y = 170 + Math.sin(time * 3 - i * 0.45) * 8;
			Draw.shadowed(g, letter, x, y, Color.WHITE);
			x += Draw.width(g, letter);
		}
		g.setFont(Draw.bold(28));
		Draw.shadowedCentered(g, "Type fast. Run faster.", w / 2, 222, Color.WHITE);
	}

	private void drawFooter(Graphics2D g, double w, double h) {
		String progress = "Level " + state.nextLevel() + " of " + GameState.LEVEL_COUNT + "     "
				+ state.getDifficulty().label + "     " + state.achievementCount() + " / " + Achievement.values().length
				+ " trophies     ";
		String stars = state.totalStars() + " / " + GameState.LEVEL_COUNT * GameState.MAX_STARS;
		String help = "F11  full screen     F9  sound " + (state.isSoundOn() || state.isEffectsOn() ? "on" : "off");
		g.setFont(Draw.bold(20));
		double chipW = Draw.width(g, progress) + 30 + Draw.width(g, stars) + 40;
		double y = h - 70;
		Draw.panel(g, 30, y, chipW, 44, 22, Draw.CHIP);
		g.setColor(Color.WHITE);
		g.drawString(progress, 50f, (float) (y + 29));
		double starX = 50 + Draw.width(g, progress) + 12;
		Draw.star(g, starX, y + 22, 12, true);
		g.setColor(Color.WHITE);
		g.drawString(stars, (float) (starX + 20), (float) (y + 29));

		g.setFont(Draw.bold(18));
		double helpW = Draw.width(g, help) + 40;
		Draw.panel(g, w - 30 - helpW, y, helpW, 44, 22, Draw.CHIP);
		g.setColor(Color.WHITE);
		g.drawString(help, (float) (w - 30 - helpW + 20), (float) (y + 28));
	}
}
