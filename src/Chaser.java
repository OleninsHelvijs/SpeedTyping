import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * What chases the runner on boss levels, one per kind of world: a boulder, a wave, a sandstorm,
 * a snowball, a storm cloud or a UFO. Drawn in code like everything else.
 */
final class Chaser {
	/** How far in front of its x position the chaser reaches (its front edge). */
	static final double REACH = 70;

	private Chaser() {
	}

	static String name(Theme theme) {
		switch (theme) {
		case BEACH:
			return "wave";
		case DESERT:
		case SUNSET:
			return "sandstorm";
		case SNOW:
			return "snowball";
		case CITY:
		case NIGHT:
			return "storm";
		case SPACE:
			return "UFO";
		default:
			return "boulder";
		}
	}

	/**
	 * Draws the chaser with its front edge at frontX, standing on groundY.
	 *
	 * @param travelled how far it has moved, to turn rolling things
	 */
	static void draw(Graphics2D g, Theme theme, double frontX, double groundY, double travelled, double time) {
		double x = frontX - REACH;
		switch (name(theme)) {
		case "wave":
			wave(g, x, groundY, time);
			break;
		case "sandstorm":
			sandstorm(g, x, groundY, time, theme == Theme.SUNSET);
			break;
		case "snowball":
			ball(g, x, groundY, travelled, new Color(246, 250, 255), new Color(170, 196, 230), new Color(205, 222, 245));
			break;
		case "storm":
			storm(g, x, groundY, time);
			break;
		case "UFO":
			ufo(g, x, groundY, time);
			break;
		default:
			ball(g, x, groundY, travelled, new Color(140, 128, 116), new Color(84, 76, 70), new Color(110, 100, 92));
			break;
		}
	}

	/** A rolling ball (boulder or snowball) with marks that turn as it rolls, and dust behind it. */
	private static void ball(Graphics2D g, double x, double groundY, double travelled, Color fill, Color edge,
			Color marks) {
		double r = REACH;
		double cy = groundY - r + 4;
		for (int k = 0; k < 5; k++) {
			double puff = (travelled * 0.05 + k * 0.2) % 1.0;
			double pr = 14 + puff * 26;
			g.setColor(Draw.alpha(marks, (int) (120 * (1 - puff))));
			g.fill(new Ellipse2D.Double(x - r - puff * 90 - pr, groundY - pr * 1.2, 2 * pr, 2 * pr));
		}
		g.setColor(new Color(0, 0, 0, 60));
		g.fill(new Ellipse2D.Double(x - r, groundY - 10, 2 * r, 16));
		g.setColor(fill);
		g.fill(new Ellipse2D.Double(x - r, cy - r, 2 * r, 2 * r));
		Graphics2D g2 = (Graphics2D) g.create();
		g2.clip(new Ellipse2D.Double(x - r, cy - r, 2 * r, 2 * r));
		g2.translate(x, cy);
		g2.rotate(travelled / r);
		g2.setColor(marks);
		g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int k = 0; k < 4; k++) {
			g2.rotate(Math.PI / 2);
			Path2D crack = new Path2D.Double();
			crack.moveTo(8, 4);
			crack.lineTo(r * 0.45, -6);
			crack.lineTo(r * 0.8, 10);
			g2.draw(crack);
		}
		g2.dispose();
		g.setColor(edge);
		g.setStroke(new BasicStroke(5f));
		g.draw(new Ellipse2D.Double(x - r, cy - r, 2 * r, 2 * r));
		eyes(g, x + r * 0.35, cy - r * 0.2, time(travelled));
	}

	private static double time(double travelled) {
		return travelled / 200;
	}

	/** A big curling wave with foam. */
	private static void wave(Graphics2D g, double x, double groundY, double time) {
		double top = groundY - 190;
		double surge = Math.sin(time * 3) * 6;
		Path2D water = new Path2D.Double();
		water.moveTo(x - 260, groundY + 4);
		water.lineTo(x - 260, top + 40);
		water.quadTo(x - 120, top - 30 + surge, x + 30, top + surge);
		water.quadTo(x + 95, top + 10 + surge, x + 80, top + 60);
		water.quadTo(x + 40, top + 30, x + 30, top + 75);
		water.quadTo(x + 60, groundY - 40, x + REACH, groundY + 4);
		water.closePath();
		g.setColor(new Color(30, 110, 190, 235));
		g.fill(water);
		g.setColor(new Color(90, 170, 230, 200));
		g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Line2D.Double(x - 200, top + 70, x - 40, top + 40));
		g.setColor(Color.WHITE);
		for (int k = 0; k < 9; k++) {
			double a = k / 8.0;
			double fx = x - 100 + a * 185 + Math.sin(time * 5 + k) * 4;
			double fy = top + 8 + Math.pow(a - 0.6, 2) * 90 + surge;
			double fr = 9 + 5 * Math.sin(time * 4 + k * 1.7);
			g.fill(new Ellipse2D.Double(fx - fr, fy - fr, 2 * fr, 2 * fr));
		}
		eyes(g, x - 20, top + 70, time);
	}

	/** A swirling cloud of dust. */
	private static void sandstorm(Graphics2D g, double x, double groundY, double time, boolean dusk) {
		Color dust = dusk ? new Color(150, 90, 110) : new Color(200, 150, 90);
		for (int k = 0; k < 14; k++) {
			double angle = time * (1.5 + k * 0.13) + k * 2.1;
			double radius = 20 + (k % 5) * 14;
			double cx = x - 40 + Math.cos(angle) * radius;
			double cy = groundY - 90 + Math.sin(angle) * radius * 0.8 - (k % 3) * 20;
			double r = 38 + (k % 4) * 9;
			g.setColor(Draw.alpha(dust, 70 + (k % 3) * 30));
			g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
		}
		g.setColor(Draw.alpha(dust.darker(), 150));
		g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int k = 0; k < 6; k++) {
			double y = groundY - 30 - k * 26;
			double shift = (time * 300 + k * 47) % 120;
			g.draw(new Line2D.Double(x - 140 + shift, y, x - 80 + shift, y - 4));
		}
		eyes(g, x, groundY - 110, time);
	}

	/** A dark cloud with rain and flashes of lightning. */
	private static void storm(Graphics2D g, double x, double groundY, double time) {
		double cy = groundY - 230;
		g.setColor(new Color(170, 190, 230, 150));
		g.setStroke(new BasicStroke(2.5f));
		for (int k = 0; k < 16; k++) {
			double rx = x - 120 + k * 13;
			double ry = cy + 30 + ((time * 500 + k * 37) % 180);
			g.draw(new Line2D.Double(rx, ry, rx - 6, ry + 18));
		}
		if ((time * 3) % 1.0 < 0.12) {
			Path2D bolt = new Path2D.Double();
			bolt.moveTo(x + 10, cy + 30);
			bolt.lineTo(x - 10, cy + 90);
			bolt.lineTo(x + 10, cy + 90);
			bolt.lineTo(x - 15, groundY);
			g.setColor(new Color(255, 245, 150));
			g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(bolt);
		}
		double[][] puffs = { { -110, 10, 46 }, { -60, -18, 58 }, { 0, -6, 62 }, { 50, 14, 46 }, { -30, 30, 50 } };
		for (double[] p : puffs) {
			g.setColor(new Color(60, 64, 88));
			g.fill(new Ellipse2D.Double(x + p[0] - p[2], cy + p[1] - p[2] * 0.75, 2 * p[2], 1.5 * p[2]));
		}
		eyes(g, x + 20, cy + 4, time);
	}

	/** A flying saucer with a tractor beam. */
	private static void ufo(Graphics2D g, double x, double groundY, double time) {
		double cy = groundY - 200 + Math.sin(time * 2.5) * 10;
		Path2D beam = new Path2D.Double();
		beam.moveTo(x - 30, cy + 10);
		beam.lineTo(x + 30, cy + 10);
		beam.lineTo(x + 90, groundY);
		beam.lineTo(x - 90, groundY);
		beam.closePath();
		g.setColor(new Color(120, 255, 160, (int) (60 + 30 * Math.sin(time * 8))));
		g.fill(beam);
		g.setColor(new Color(150, 230, 255, 200));
		g.fill(new Ellipse2D.Double(x - 34, cy - 42, 68, 56));
		g.setColor(new Color(170, 176, 196));
		g.fill(new Ellipse2D.Double(x - 95, cy - 14, 190, 40));
		g.setColor(new Color(110, 116, 140));
		g.setStroke(new BasicStroke(3f));
		g.draw(new Ellipse2D.Double(x - 95, cy - 14, 190, 40));
		for (int k = 0; k < 6; k++) {
			boolean on = ((int) (time * 6) + k) % 2 == 0;
			g.setColor(on ? new Color(255, 230, 90) : new Color(255, 120, 200));
			g.fill(new Ellipse2D.Double(x - 75 + k * 28, cy + 2, 10, 10));
		}
		eyes(g, x, cy - 20, time);
	}

	/** Two angry eyes, so the chaser has a face. */
	private static void eyes(Graphics2D g, double cx, double cy, double time) {
		boolean blink = (time * 0.7) % 1.0 < 0.06;
		for (int k = -1; k <= 1; k += 2) {
			double ex = cx + k * 15;
			g.setColor(Color.WHITE);
			g.fill(new Ellipse2D.Double(ex - 10, cy - (blink ? 2 : 10), 20, blink ? 4 : 20));
			if (!blink) {
				g.setColor(Color.BLACK);
				g.fill(new Ellipse2D.Double(ex - 1, cy - 4, 9, 9));
			}
			g.setColor(Color.BLACK);
			g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(new Line2D.Double(ex - 11, cy - 14 + k * 4, ex + 11, cy - 14 - k * 4));
		}
	}
}
