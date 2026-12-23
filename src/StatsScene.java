import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Your numbers: characters typed, accuracy, speed, streaks; a chart of your speed over the latest
 * levels; and a keyboard heat map that shows which keys you know well and which need practice.
 */
final class StatsScene extends Scene {
	private static final Color YELLOW = new Color(240, 200, 40);
	private final Button back;
	private Scenery scenery;
	private Theme theme = Theme.MEADOW;

	StatsScene(GameWindow window, GameState state) {
		super(window, state);
		back = new Button("Back", "Esc", window::showMenu);
		buttons.add(back);
		scenery = new Scenery(theme, 88);
	}

	@Override
	void onShow() {
		theme = currentTheme();
		scenery = new Scenery(theme, 88);
		focus = 0;
	}

	@Override
	boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
			window.showMenu();
			return true;
		}
		return navigateButtons(e);
	}

	@Override
	Theme ambience() {
		return theme;
	}

	@Override
	void paint(Graphics2D g, double w, double h) {
		scenery.draw(g, w, h, Math.round(h * 0.8), time * 40, time);
		double pw = Math.min(1200, w - 40);
		double ph = 660;
		double px = w / 2 - pw / 2;
		double py = Math.max(16, h / 2 - ph / 2);
		Draw.panel(g, px, py, pw, ph, 40, Draw.CHIP);
		double left = px + 40;
		double inner = pw - 80;

		g.setFont(Draw.heavy(40));
		g.setColor(Color.WHITE);
		g.drawString("Your stats", (float) left, (float) (py + 58));

		KeyStats keys = state.keyStats();
		long right = keys.totalHits();
		long wrong = keys.totalMisses();
		List<int[]> runs = state.history();
		int recent = 0;
		int count = Math.min(10, runs.size());
		for (int i = runs.size() - count; i < runs.size(); i++) {
			recent += runs.get(i)[0];
		}
		String[][] boxes = {
				{ String.format("%,d", right), "characters typed" },
				{ right + wrong == 0 ? "-" : Math.round(100.0 * right / (right + wrong)) + "%", "accuracy" },
				{ state.bestSpeed() == 0 ? "-" : String.valueOf(state.bestSpeed()), "best a minute" },
				{ count == 0 ? "-" : String.valueOf(recent / count), "average, last 10" },
				{ String.valueOf(state.bestStreak()), "best streak" },
				{ String.valueOf(state.levelsFinished()), "levels finished" },
		};
		double gap = 14;
		double bw = (inner - gap * (boxes.length - 1)) / boxes.length;
		for (int i = 0; i < boxes.length; i++) {
			double bx = left + i * (bw + gap);
			Draw.panel(g, bx, py + 84, bw, 92, 24, new Color(255, 255, 255, 28));
			g.setFont(Draw.heavy(32));
			g.setColor(Color.WHITE);
			Draw.centered(g, boxes[i][0], bx + bw / 2, py + 132);
			g.setFont(Draw.text(17));
			g.setColor(new Color(215, 220, 232));
			Draw.centered(g, boxes[i][1], bx + bw / 2, py + 162);
		}

		double chartW = inner * 0.47;
		label(g, "Characters a minute, latest levels", left, py + 214);
		drawChart(g, runs, left, py + 228, chartW, 300);

		double kx = left + chartW + 40;
		double kw = inner - chartW - 40;
		label(g, "Your keyboard", kx, py + 214);
		double keysBottom = drawKeyboard(g, kx, py + 228, kw);
		drawLegend(g, kx, keysBottom + 34);

		List<Character> weak = keys.weakest(5);
		g.setFont(Draw.bold(22));
		g.setColor(Color.WHITE);
		String practise;
		if (keys.isEmpty()) {
			practise = "Play a level and your keys light up here.";
		} else if (weak.isEmpty()) {
			practise = "No weak keys right now. Nice!";
		} else {
			StringBuilder text = new StringBuilder("Practise next:  ");
			for (char c : weak) {
				text.append(c).append("   ");
			}
			practise = text.toString().trim();
		}
		g.drawString(practise, (float) kx, (float) (keysBottom + 84));
		g.setFont(Draw.text(18));
		g.setColor(new Color(215, 220, 232));
		g.drawString(state.isCoachOn() ? "The coach puts more of these into your levels." : "Turn the coach on in Options to practise them.",
				(float) kx, (float) (keysBottom + 114));

		back.place(left, py + ph - 70, 190, 52);
		drawButtons(g, theme.accent);
	}

	private void drawChart(Graphics2D g, List<int[]> runs, double x, double y, double w, double h) {
		Draw.panel(g, x, y, w, h, 20, new Color(255, 255, 255, 22));
		if (runs.isEmpty()) {
			g.setFont(Draw.text(20));
			g.setColor(new Color(225, 230, 240));
			Draw.middle(g, "Finish a level to see your speed here.", x + w / 2, y + h / 2);
			return;
		}
		int max = 60;
		for (int[] run : runs) {
			max = Math.max(max, run[0]);
		}
		// A round step for the four grid lines.
		int step = 10;
		for (int nice : new int[] { 10, 20, 25, 50, 100, 150, 200, 250, 500, 1000 }) {
			step = nice;
			if (nice * 4 >= max) {
				break;
			}
		}
		int top = step * 4;
		double ax = x + 58;
		double aw = w - 80;
		double ay = y + 22;
		double ah = h - 60;
		g.setFont(Draw.text(15));
		for (int k = 0; k <= 4; k++) {
			double ly = ay + ah * (1 - k / 4.0);
			g.setColor(new Color(255, 255, 255, 40));
			g.setStroke(new BasicStroke(1f));
			g.draw(new Line2D.Double(ax, ly, ax + aw, ly));
			g.setColor(new Color(215, 220, 232));
			String value = String.valueOf(top * k / 4);
			g.drawString(value, (float) (ax - 12 - Draw.width(g, value)), (float) (ly + 5));
		}
		g.drawString("older", (float) ax, (float) (y + h - 12));
		g.drawString("latest", (float) (ax + aw - Draw.width(g, "latest")), (float) (y + h - 12));

		Path2D line = new Path2D.Double();
		List<double[]> points = new ArrayList<>();
		for (int k = 0; k < runs.size(); k++) {
			double px = runs.size() == 1 ? ax + aw / 2 : ax + aw * k / (runs.size() - 1);
			double py = ay + ah * (1 - runs.get(k)[0] / (double) top);
			points.add(new double[] { px, py });
			if (k == 0) {
				line.moveTo(px, py);
			} else {
				line.lineTo(px, py);
			}
		}
		g.setColor(theme.accent);
		g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(line);
		for (double[] p : points) {
			g.setColor(Color.WHITE);
			g.fill(new Ellipse2D.Double(p[0] - 4.5, p[1] - 4.5, 9, 9));
		}
	}

	/** Draws the layout's keys coloured by how well you know them. Returns the bottom edge. */
	private double drawKeyboard(Graphics2D g, double x, double y, double w) {
		Layout layout = state.getLayout();
		double gap = 6;
		double[] stagger = { 0, 0.5, 0.75, 1.25 };
		int widest = 0;
		for (int r = 0; r < layout.rows.length; r++) {
			widest = Math.max(widest, layout.rows[r].length());
		}
		double ks = Math.min(46, (w - (widest - 1) * gap) / (widest + 1.25));
		for (int r = 0; r < layout.rows.length; r++) {
			String row = layout.rows[r];
			double ry = y + r * (ks + gap);
			for (int i = 0; i < row.length(); i++) {
				char c = row.charAt(i);
				double kx = x + (stagger[r] + i) * (ks + gap) - stagger[r] * gap;
				Color fill = heat(layout, r, i);
				Draw.panel(g, kx, ry, ks, ks, 9, fill);
				g.setFont(Draw.mono(ks * 0.48));
				g.setColor(fill.getAlpha() < 200 ? Color.WHITE : Draw.INK);
				Draw.middle(g, String.valueOf(c), kx + ks / 2, ry + ks / 2);
			}
		}
		return y + layout.rows.length * (ks + gap);
	}

	/** Grey for keys not typed enough yet; green (strong) through yellow to red (weak) otherwise. */
	private Color heat(Layout layout, int row, int index) {
		char base = layout.rows[row].charAt(index);
		List<Character> chars = new ArrayList<>();
		chars.add(base);
		chars.add(layout.shiftedRows[row].charAt(index));
		String extra = layout.extra + layout.extra.toUpperCase(java.util.Locale.ROOT);
		for (int i = 0; i < extra.length(); i++) {
			char c = extra.charAt(i);
			if (layout.keyFor(c) == base && layout.rows[row].indexOf(c) < 0) {
				chars.add(c);
			}
		}
		KeyStats keys = state.keyStats();
		int tries = 0;
		double weighted = 0;
		for (char c : chars) {
			int t = keys.tries(c);
			tries += t;
			weighted += keys.weight(c) * t;
		}
		if (tries < KeyStats.MIN_TRIES) {
			return new Color(255, 255, 255, 55);
		}
		return colour(Math.max(0, Math.min(1, (weighted / tries - 1) / 2)));
	}

	/** 0 strong, 1 weak. */
	private static Color colour(double weakness) {
		return weakness < 0.5 ? Draw.mix(Draw.GREEN, YELLOW, weakness * 2) : Draw.mix(YELLOW, Draw.RED, (weakness - 0.5) * 2);
	}

	private void drawLegend(Graphics2D g, double x, double y) {
		Object[][] items = { { colour(0), "strong" }, { colour(0.5), "OK" }, { colour(1), "needs practice" },
				{ new Color(255, 255, 255, 55), "not typed yet" } };
		g.setFont(Draw.text(17));
		double cx = x;
		for (Object[] item : items) {
			Draw.panel(g, cx, y - 15, 20, 20, 6, (Color) item[0]);
			g.setColor(new Color(225, 230, 240));
			g.drawString((String) item[1], (float) (cx + 28), (float) y);
			cx += 28 + Draw.width(g, (String) item[1]) + 22;
		}
	}

	private static void label(Graphics2D g, String text, double x, double y) {
		g.setFont(Draw.bold(21));
		g.setColor(new Color(255, 214, 110));
		g.drawString(text, (float) x, (float) y);
	}
}
