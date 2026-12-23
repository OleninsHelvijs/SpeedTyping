import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Choose a level: one page per world, 10 levels per page, 100 in total. Arrow keys move, Page Up
 * and Page Down (or the mouse wheel) change world, Enter plays.
 */
final class LevelSelectScene extends Scene {
	private static final int COLUMNS = 5;
	private static final double TILE = 150;
	private static final double GAP = 26;
	private static final double GRID_TOP = 212;

	private final Scenery[] sceneries = new Scenery[GameState.WORLDS];
	private final Button back;
	private int world = 1;
	private int selected = 1;
	/** Slide-in animation when the world changes: 1 or -1 at the start, 0 when settled. */
	private double slide;
	private double locked;
	private double camera;

	// Where things were drawn last, for mouse clicks: {x, y, width, height}.
	private final double[][] tiles = new double[GameState.LEVELS_PER_WORLD][4];
	private final double[][] arrows = new double[2][4];
	private final double[][] dots = new double[GameState.WORLDS][4];

	LevelSelectScene(GameWindow window, GameState state) {
		super(window, state);
		for (int i = 0; i < sceneries.length; i++) {
			sceneries[i] = new Scenery(LevelDefinition.firstOfWorld(i + 1).theme, 1000 + i);
		}
		back = new Button("Back", "Esc", window::showMenu);
		buttons.add(back);
	}

	@Override
	void onShow() {
		selected = state.nextLevel();
		world = GameState.worldOf(selected);
		slide = 0;
		focus = -1;
	}

	@Override
	void update(double dt) {
		super.update(dt);
		camera += dt * 35;
		slide -= slide * Math.min(1, dt * 10);
		if (Math.abs(slide) < 0.001) {
			slide = 0;
		}
		locked = Math.max(0, locked - dt);
	}

	private static int stage(int level) {
		return (level - 1) % GameState.LEVELS_PER_WORLD + 1;
	}

	private void select(int level) {
		if (level < 1 || level > GameState.LEVEL_COUNT) {
			return;
		}
		int newWorld = GameState.worldOf(level);
		if (level != selected) {
			window.sfx(Sfx.MOVE);
		}
		if (newWorld != world) {
			slide = newWorld > world ? 1 : -1;
			world = newWorld;
		}
		selected = level;
	}

	private void changeWorld(int delta) {
		int newWorld = world + delta;
		if (delta == 0 || newWorld < 1 || newWorld > GameState.WORLDS) {
			return;
		}
		slide = Math.signum(delta);
		window.sfx(Sfx.MOVE, 0.8);
		selected = GameState.firstLevelOf(newWorld) + stage(selected) - 1;
		world = newWorld;
	}

	private void play(int level) {
		if (state.isUnlocked(level)) {
			window.sfx(Sfx.SELECT);
			window.startLevel(level);
		} else {
			window.sfx(Sfx.LOCKED);
			locked = 0.4;
		}
	}

	@Override
	boolean keyPressed(KeyEvent e) {
		switch (e.getKeyCode()) {
		case KeyEvent.VK_ESCAPE:
		case KeyEvent.VK_BACK_SPACE:
			window.showMenu();
			return true;
		case KeyEvent.VK_LEFT:
			select(selected - 1);
			return true;
		case KeyEvent.VK_RIGHT:
			select(selected + 1);
			return true;
		case KeyEvent.VK_UP:
			if (stage(selected) > COLUMNS) {
				select(selected - COLUMNS);
			}
			return true;
		case KeyEvent.VK_DOWN:
			if (stage(selected) <= COLUMNS) {
				select(selected + COLUMNS);
			}
			return true;
		case KeyEvent.VK_PAGE_UP:
			changeWorld(-1);
			return true;
		case KeyEvent.VK_PAGE_DOWN:
			changeWorld(1);
			return true;
		case KeyEvent.VK_HOME:
			select(state.nextLevel());
			return true;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_SPACE:
			play(selected);
			return true;
		default:
			return false;
		}
	}

	private static boolean inside(double[] r, double x, double y) {
		return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
	}

	@Override
	boolean mouseMoved(double x, double y) {
		focus = back.contains(x, y) ? 0 : -1;
		if (focus == 0) {
			return true;
		}
		for (int i = 0; i < tiles.length; i++) {
			if (inside(tiles[i], x, y)) {
				selected = GameState.firstLevelOf(world) + i;
				return true;
			}
		}
		for (double[] r : arrows) {
			if (inside(r, x, y)) {
				return true;
			}
		}
		for (double[] r : dots) {
			if (inside(r, x, y)) {
				return true;
			}
		}
		return false;
	}

	@Override
	void mousePressed(double x, double y) {
		if (back.contains(x, y)) {
			back.action.run();
			return;
		}
		for (int i = 0; i < tiles.length; i++) {
			if (inside(tiles[i], x, y)) {
				selected = GameState.firstLevelOf(world) + i;
				play(selected);
				return;
			}
		}
		if (inside(arrows[0], x, y)) {
			changeWorld(-1);
		} else if (inside(arrows[1], x, y)) {
			changeWorld(1);
		}
		for (int i = 0; i < dots.length; i++) {
			if (inside(dots[i], x, y)) {
				changeWorld(i + 1 - world);
			}
		}
	}

	@Override
	void mouseWheel(int rotation) {
		changeWorld(rotation > 0 ? 1 : -1);
	}

	@Override
	Theme ambience() {
		return LevelDefinition.firstOfWorld(world).theme;
	}

	@Override
	void paint(Graphics2D g, double w, double h) {
		LevelDefinition first = LevelDefinition.firstOfWorld(world);
		Theme theme = first.theme;
		sceneries[world - 1].draw(g, w, h, Math.round(h * 0.82), camera, time);
		double cx = w / 2;

		// Header.
		double headerW = 760;
		Draw.panel(g, cx - headerW / 2, 18, headerW, 140, 36, Draw.CHIP);
		g.setFont(Draw.bold(20));
		g.setColor(theme.accent);
		Draw.centered(g, "WORLD " + world + " OF " + GameState.WORLDS + "   \u00b7   " + theme.label.toUpperCase(), cx, 52);
		g.setFont(Draw.heavy(50));
		g.setColor(Color.WHITE);
		Draw.centered(g, first.worldName, cx, 108);
		g.setFont(Draw.text(22));
		g.setColor(new Color(225, 230, 240));
		Draw.centered(g, "Practise: " + first.focusLabel, cx, 142);

		drawDots(g, cx, 186);

		// The 10 levels of this world.
		double gridW = COLUMNS * TILE + (COLUMNS - 1) * GAP;
		double gridH = 2 * TILE + GAP;
		double gx = cx - gridW / 2;
		double offset = slide * w;
		for (int i = 0; i < GameState.LEVELS_PER_WORLD; i++) {
			double tx = gx + (i % COLUMNS) * (TILE + GAP);
			double ty = GRID_TOP + (i / COLUMNS) * (TILE + GAP);
			tiles[i] = new double[] { tx, ty, TILE, TILE };
			drawTile(g, first.number + i, tx + offset, ty, theme);
		}
		drawArrow(g, 0, gx - 80, GRID_TOP + gridH / 2, world > 1);
		drawArrow(g, 1, gx + gridW + 80, GRID_TOP + gridH / 2, world < GameState.WORLDS);

		drawInfo(g, cx, GRID_TOP + gridH + 18);

		back.place(30, h - 84, 180, 58);
		drawButtons(g, theme.accent);
		drawStatus(g, w, h - 84);
	}

	private void drawTile(Graphics2D g, int level, double tx, double ty, Theme theme) {
		boolean unlocked = state.isUnlocked(level);
		boolean isSelected = level == selected;
		boolean isNext = level == state.nextLevel() && !state.isCompleted(level);
		double grow = isSelected ? 10 : 0;
		double shake = isSelected && locked > 0 ? Math.sin(time * 60) * 8 * locked / 0.4 : 0;
		double x = tx - grow / 2 + shake;
		double y = ty - grow / 2 - (isSelected ? 4 : 0);
		double s = TILE + grow;

		Draw.panel(g, x + 3, y + 8, s, s, 34, new Color(0, 0, 0, 70));
		Draw.panel(g, x, y, s, s, 34, unlocked ? new Color(255, 255, 255, 238) : new Color(28, 32, 50, 200));
		if (isSelected) {
			Draw.outline(g, x, y, s, s, 34, locked > 0 ? Draw.RED : theme.accent, 6f);
		} else if (isNext) {
			Draw.outline(g, x, y, s, s, 34, Draw.alpha(theme.accent, (int) (150 + 100 * Math.sin(time * 4))), 3f);
		}

		g.setFont(Draw.heavy(50));
		g.setColor(unlocked ? Draw.INK : new Color(255, 255, 255, 120));
		Draw.middle(g, String.valueOf(level), x + s / 2, y + s * 0.42);
		if (LevelDefinition.get(level).boss) {
			// Boss levels wear a red badge.
			g.setFont(Draw.bold(15));
			double bw = Draw.width(g, "BOSS") + 18;
			Draw.panel(g, x + s / 2 - bw / 2, y - 12, bw, 24, 12, Draw.RED);
			g.setColor(Color.WHITE);
			Draw.middle(g, "BOSS", x + s / 2, y);
		}

		double rowY = y + s * 0.77;
		if (!unlocked) {
			Draw.lock(g, x + s / 2, rowY - 6, 24, new Color(255, 255, 255, 150));
		} else if (isNext) {
			Draw.panel(g, x + s / 2 - 36, rowY - 15, 72, 30, 30, theme.accent);
			g.setFont(Draw.bold(17));
			g.setColor(Color.WHITE);
			Draw.middle(g, "PLAY", x + s / 2, rowY);
		} else {
			for (int k = 0; k < GameState.MAX_STARS; k++) {
				Draw.star(g, x + s / 2 + (k - 1) * 32, rowY, 13, k < state.bestStars(level));
			}
		}
	}

	private void drawArrow(Graphics2D g, int index, double cx, double cy, boolean enabled) {
		double r = 32;
		arrows[index] = new double[] { cx - r, cy - r, 2 * r, 2 * r };
		g.setColor(new Color(0, 0, 0, enabled ? 70 : 30));
		g.fill(new Ellipse2D.Double(cx - r + 2, cy - r + 5, 2 * r, 2 * r));
		g.setColor(enabled ? Draw.SOFT_WHITE : new Color(255, 255, 255, 70));
		g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
		double d = index == 0 ? -1 : 1;
		Path2D p = new Path2D.Double();
		p.moveTo(cx - d * 8, cy - 14);
		p.lineTo(cx + d * 10, cy);
		p.lineTo(cx - d * 8, cy + 14);
		g.setColor(enabled ? Draw.INK : new Color(30, 34, 48, 90));
		g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(p);
	}

	/** One dot per world; the current one is bigger. Finished worlds are gold. */
	private void drawDots(Graphics2D g, double cx, double cy) {
		double spacing = 30;
		double start = cx - spacing * (GameState.WORLDS - 1) / 2;
		for (int i = 0; i < GameState.WORLDS; i++) {
			int dotWorld = i + 1;
			double x = start + i * spacing;
			double r = dotWorld == world ? 9 : 6;
			dots[i] = new double[] { x - 13, cy - 13, 26, 26 };
			Color color;
			if (dotWorld == world) {
				color = Color.WHITE;
			} else if (state.isCompleted(GameState.firstLevelOf(dotWorld) + GameState.LEVELS_PER_WORLD - 1)) {
				color = Draw.GOLD;
			} else if (state.isUnlocked(GameState.firstLevelOf(dotWorld))) {
				color = new Color(255, 255, 255, 190);
			} else {
				color = new Color(255, 255, 255, 80);
			}
			g.setColor(new Color(0, 0, 0, 80));
			g.fill(new Ellipse2D.Double(x - r - 2, cy - r - 2, 2 * r + 4, 2 * r + 4));
			g.setColor(color);
			g.fill(new Ellipse2D.Double(x - r, cy - r, 2 * r, 2 * r));
		}
	}

	private void drawInfo(Graphics2D g, double cx, double y) {
		LevelDefinition level = LevelDefinition.get(selected);
		String text;
		if (!state.isUnlocked(selected)) {
			text = "Level " + selected + " is locked. Finish level " + (selected - 1) + " first.";
		} else {
			text = "Level " + selected + "   \u00b7   " + level.keyCount + " characters";
			if (level.boss) {
				text += "   \u00b7   boss: outrun the " + level.chaserName();
			} else if (state.getDifficulty().timed) {
				text += "   \u00b7   " + level.expertSeconds + " seconds";
			}
			text += state.isCompleted(selected) ? "   \u00b7   best score " + state.bestScore(selected)
					: "   \u00b7   press Enter to play";
		}
		g.setFont(Draw.bold(22));
		double tw = Draw.width(g, text) + 50;
		Draw.panel(g, cx - tw / 2, y, tw, 50, 25, Draw.CHIP);
		g.setColor(Color.WHITE);
		Draw.middle(g, text, cx, y + 25);
	}

	/** Difficulty, lives, score and stars, bottom right. */
	private void drawStatus(Graphics2D g, double w, double y) {
		boolean lives = state.getDifficulty().usesLives;
		String difficulty = state.getDifficulty().label;
		String score = "Score " + state.totalScore();
		String stars = state.totalStars() + " / " + GameState.LEVEL_COUNT * GameState.MAX_STARS;
		g.setFont(Draw.bold(21));
		double width = 30 + Draw.width(g, difficulty) + 26 + (lives ? GameState.MAX_LIVES * 28 + 18 : 0)
				+ Draw.width(g, score) + 30 + 26 + Draw.width(g, stars) + 26;
		double x = w - 30 - width;
		Draw.panel(g, x, y, width, 58, 29, Draw.CHIP);
		double cy = y + 29;
		double cursor = x + 26;
		g.setColor(Color.WHITE);
		Draw.middle(g, difficulty, cursor + Draw.width(g, difficulty) / 2, cy);
		cursor += Draw.width(g, difficulty) + 26;
		if (lives) {
			for (int i = 0; i < GameState.MAX_LIVES; i++) {
				Draw.heart(g, cursor + 12 + i * 28, cy, 24, i < state.getLives());
			}
			cursor += GameState.MAX_LIVES * 28 + 18;
		}
		g.setColor(Color.WHITE);
		Draw.middle(g, score, cursor + Draw.width(g, score) / 2, cy);
		cursor += Draw.width(g, score) + 30;
		Draw.star(g, cursor + 12, cy, 13, true);
		g.setColor(Color.WHITE);
		Draw.middle(g, stars, cursor + 26 + Draw.width(g, stars) / 2, cy);
	}
}
