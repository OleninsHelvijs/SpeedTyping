import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * A theme's landscape, generated from a random seed: sky, sun or moon, far hills (or sea,
 * mountains, city), trees and other props, and the ground the runner stands on.
 *
 * The scenery scrolls with a camera position. Far things move slower than near ones (parallax),
 * and the whole layout repeats every PERIOD pixels so it never runs out.
 */
final class Scenery {
	private static final double PERIOD = 3200;
	private static final double FAR_SPEED = 0.25;
	private static final double MID_SPEED = 0.4;
	private static final double PROP_SPEED = 0.6;

	private final Theme theme;
	/** {x, size, seed} for each far hill, mountain or building. */
	private final double[][] far;
	/** {x, size} for each tree, cactus or lamp. */
	private final double[][] props;
	/** {x, y, size, phase} for each cloud, star or snowflake. */
	private final double[][] sky;

	private interface Painter {
		void at(double screenX);
	}

	Scenery(Theme theme, long seed) {
		this.theme = theme;
		Random r = new Random(seed);
		int farCount = theme.farType == Theme.Far.CITY ? 30 : theme.farType == Theme.Far.SEA ? 0 : 10;
		far = new double[farCount][];
		for (int i = 0; i < farCount; i++) {
			far[i] = new double[] { PERIOD * (i + r.nextDouble() * 0.8) / farCount, 0.6 + r.nextDouble() * 0.8,
					r.nextInt(1_000_000) };
		}
		int propCount = theme.prop == Theme.Prop.NONE ? 0 : 14;
		props = new double[propCount][];
		for (int i = 0; i < propCount; i++) {
			props[i] = new double[] { PERIOD * (i + r.nextDouble() * 0.7) / propCount, 0.7 + r.nextDouble() * 0.6 };
		}
		int skyCount = theme.sky == Theme.Sky.CLOUDS ? 10 : theme.sky == Theme.Sky.STARS ? 170
				: theme.sky == Theme.Sky.SNOW ? 180 : 0;
		sky = new double[skyCount][];
		for (int i = 0; i < skyCount; i++) {
			sky[i] = new double[] { r.nextDouble() * PERIOD, r.nextDouble(), 0.7 + r.nextDouble() * 0.7,
					r.nextDouble() * Math.PI * 2 };
		}
	}

	/**
	 * Draws the whole scene.
	 *
	 * @param groundY where the ground starts (the runner's feet)
	 * @param camera  how far the view has scrolled to the right
	 * @param time    seconds since the screen opened, for clouds, stars and snow
	 */
	void draw(Graphics2D g, double w, double h, double groundY, double camera, double time) {
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setPaint(new GradientPaint(0, 0, theme.skyTop, 0, (float) groundY, theme.skyBottom));
			g2.fill(new Rectangle2D.Double(0, 0, w, groundY + 1));
			drawLight(g2, w, groundY);
			if (theme.sky == Theme.Sky.STARS) {
				drawStars(g2, w, groundY, camera, time);
			} else if (theme.sky == Theme.Sky.CLOUDS) {
				drawClouds(g2, w, groundY, camera, time);
			}
			drawFar(g2, w, groundY, camera, time);
			drawProps(g2, w, groundY, camera);
			drawGround(g2, w, h, groundY, camera);
			if (theme.sky == Theme.Sky.SNOW) {
				drawSnow(g2, w, h, camera, time);
			}
		} finally {
			g2.dispose();
		}
	}

	/** Calls the painter at every screen position where something at worldX shows, for a layer at the given speed. */
	private static void repeat(double worldX, double camera, double speed, double w, double margin, Painter painter) {
		double start = wrap(worldX - camera * speed + margin, PERIOD) - margin;
		for (double x = start; x < w + margin; x += PERIOD) {
			painter.at(x);
		}
	}

	private static double wrap(double value, double period) {
		double m = value % period;
		return m < 0 ? m + period : m;
	}

	private static void circle(Graphics2D g, double cx, double cy, double r) {
		g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
	}

	private void drawLight(Graphics2D g, double w, double groundY) {
		switch (theme.light) {
		case SUN:
			glow(g, w * 0.8, groundY * 0.25, 52, new Color(255, 246, 200), new Color(255, 236, 150));
			break;
		case LOW_SUN:
			glow(g, w * 0.7, groundY - 40, 95, new Color(255, 200, 130), new Color(255, 196, 110));
			break;
		case MOON:
			double mx = w * 0.8;
			double my = groundY * 0.24;
			glow(g, mx, my, 42, new Color(220, 230, 255), new Color(242, 242, 228));
			g.setColor(new Color(212, 212, 196));
			circle(g, mx - 12, my - 8, 8);
			circle(g, mx + 14, my + 10, 6);
			circle(g, mx + 4, my - 18, 4);
			break;
		case PLANET:
			double px = w * 0.78;
			double py = groundY * 0.3;
			glow(g, px, py, 70, new Color(200, 120, 255), new Color(186, 104, 236));
			g.setColor(new Color(150, 80, 210));
			g.fill(new Rectangle2D.Double(px - 66, py - 8, 132, 14));
			Graphics2D ring = (Graphics2D) g.create();
			ring.rotate(-0.3, px, py);
			ring.setColor(new Color(245, 210, 255, 190));
			ring.setStroke(new BasicStroke(6f));
			ring.draw(new Ellipse2D.Double(px - 120, py - 24, 240, 48));
			ring.dispose();
			break;
		default:
			break;
		}
	}

	private static void glow(Graphics2D g, double cx, double cy, double r, Color glow, Color core) {
		for (int k = 3; k >= 1; k--) {
			g.setColor(Draw.alpha(glow, 34));
			circle(g, cx, cy, r * (1 + k * 0.32));
		}
		g.setColor(core);
		circle(g, cx, cy, r);
	}

	private void drawClouds(Graphics2D g, double w, double groundY, double camera, double time) {
		g.setColor(theme.dark ? new Color(255, 220, 230, 70) : new Color(255, 255, 255, 225));
		for (double[] c : sky) {
			double s = c[2] * 55;
			double y = 30 + c[1] * groundY * 0.42;
			repeat(c[0], camera + time * 60, 0.15, w, 300, x -> {
				g.fill(new Ellipse2D.Double(x, y, 2.4 * s, 0.9 * s));
				g.fill(new Ellipse2D.Double(x + 0.5 * s, y - 0.45 * s, 1.3 * s, 1.1 * s));
				g.fill(new Ellipse2D.Double(x + 1.1 * s, y - 0.25 * s, 1.1 * s, 0.9 * s));
			});
		}
	}

	private void drawStars(Graphics2D g, double w, double groundY, double camera, double time) {
		for (double[] s : sky) {
			double y = s[1] * groundY * 0.85;
			int a = (int) (150 + 105 * Math.sin(time * 1.8 + s[3]));
			double size = s[2] * 2.4;
			g.setColor(new Color(255, 255, 230, Math.max(30, Math.min(255, a))));
			repeat(s[0], camera, 0.03, w, 10, x -> circle(g, x, y, size));
		}
	}

	private void drawSnow(Graphics2D g, double w, double h, double camera, double time) {
		g.setColor(new Color(255, 255, 255, 220));
		for (double[] s : sky) {
			double y = wrap(s[1] * h + time * (30 + 25 * s[2]), h + 20) - 10;
			double drift = Math.sin(time * 0.8 + s[3]) * 25;
			double size = s[2] * 3;
			repeat(s[0] + drift, camera, 0.7, w, 10, x -> circle(g, x, y, size));
		}
	}

	private void drawFar(Graphics2D g, double w, double groundY, double camera, double time) {
		switch (theme.farType) {
		case SEA:
			drawSea(g, w, groundY, camera, time);
			break;
		case CITY:
			drawCity(g, w, groundY, camera);
			break;
		default:
			drawHills(g, w, groundY, camera, theme.far, FAR_SPEED, 1.0);
			drawHills(g, w, groundY, camera + PERIOD / 2, Draw.mix(theme.far, theme.near, 0.4), MID_SPEED, 0.6);
			break;
		}
	}

	/** Hills, dunes or mountains, depending on the theme. */
	private void drawHills(Graphics2D g, double w, double groundY, double camera, Color color, double speed,
			double scale) {
		g.setColor(color);
		for (double[] f : far) {
			double size = f[1] * scale;
			repeat(f[0], camera, speed, w, 700, x -> {
				if (theme.farType == Theme.Far.MOUNTAINS) {
					double half = size * 240;
					double height = size * 280;
					Path2D p = new Path2D.Double();
					p.moveTo(x - half, groundY + 2);
					p.lineTo(x, groundY - height);
					p.lineTo(x + half, groundY + 2);
					p.closePath();
					g.setColor(color);
					g.fill(p);
					Path2D cap = new Path2D.Double();
					cap.moveTo(x - half * 0.24, groundY - height * 0.76);
					cap.lineTo(x, groundY - height);
					cap.lineTo(x + half * 0.24, groundY - height * 0.76);
					cap.lineTo(x + half * 0.08, groundY - height * 0.8);
					cap.lineTo(x - half * 0.06, groundY - height * 0.74);
					cap.closePath();
					g.setColor(new Color(250, 252, 255, 235));
					g.fill(cap);
				} else {
					boolean dunes = theme.farType == Theme.Far.DUNES;
					double rx = size * (dunes ? 340 : 260);
					double ry = size * (dunes ? 95 : 150);
					g.setColor(color);
					g.fill(new Ellipse2D.Double(x - rx, groundY - ry, 2 * rx, 2 * ry));
				}
			});
		}
	}

	private void drawSea(Graphics2D g, double w, double groundY, double camera, double time) {
		double top = groundY - 110;
		g.setColor(theme.far);
		g.fill(new Rectangle2D.Double(0, top, w, 112));
		g.setColor(Draw.mix(theme.far, Color.WHITE, 0.35));
		g.fill(new Rectangle2D.Double(0, top, w, 4));
		g.setColor(new Color(255, 255, 255, 110));
		g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int row = 0; row < 4; row++) {
			double y = top + 22 + row * 24;
			double spacing = 150 + row * 30;
			double offset = wrap(camera * (FAR_SPEED + row * 0.08) - time * (14 + row * 6) + row * 70, spacing);
			for (double x = -offset; x < w + spacing; x += spacing) {
				g.draw(new Line2D.Double(x, y, x + 34 + row * 6, y));
			}
		}
	}

	private void drawCity(Graphics2D g, double w, double groundY, double camera) {
		for (double[] f : far) {
			double width = 50 + f[1] * 60;
			double height = 90 + f[1] * 190;
			long seed = (long) f[2];
			repeat(f[0], camera, 0.3, w, 300, x -> {
				g.setColor(theme.far);
				g.fill(new Rectangle2D.Double(x, groundY - height, width, height + 2));
				Random lit = new Random(seed);
				g.setColor(new Color(255, 214, 120, 200));
				for (double wy = groundY - height + 14; wy < groundY - 20; wy += 26) {
					for (double wx = x + 10; wx < x + width - 14; wx += 18) {
						if (lit.nextDouble() < 0.35) {
							g.fill(new Rectangle2D.Double(wx, wy, 8, 12));
						}
					}
				}
			});
		}
	}

	private void drawProps(Graphics2D g, double w, double groundY, double camera) {
		Color trunk = theme.dark ? Draw.mix(theme.near, Color.BLACK, 0.3) : new Color(118, 84, 52);
		for (double[] p : props) {
			double s = p[1];
			repeat(p[0], camera, PROP_SPEED, w, 200, x -> {
				switch (theme.prop) {
				case TREES:
					g.setColor(trunk);
					g.fill(new Rectangle2D.Double(x - 6 * s, groundY - 64 * s, 12 * s, 66 * s));
					g.setColor(theme.near);
					circle(g, x, groundY - 92 * s, 40 * s);
					circle(g, x - 24 * s, groundY - 72 * s, 26 * s);
					circle(g, x + 24 * s, groundY - 74 * s, 28 * s);
					break;
				case PINES:
				case SNOWY_PINES:
					g.setColor(trunk);
					g.fill(new Rectangle2D.Double(x - 5 * s, groundY - 22 * s, 10 * s, 24 * s));
					for (int k = 0; k < 3; k++) {
						double base = groundY - 18 * s - k * 34 * s;
						double half = (44 - k * 9) * s;
						Path2D tri = new Path2D.Double();
						tri.moveTo(x - half, base);
						tri.lineTo(x, base - 58 * s);
						tri.lineTo(x + half, base);
						tri.closePath();
						g.setColor(theme.near);
						g.fill(tri);
						if (theme.prop == Theme.Prop.SNOWY_PINES) {
							Path2D tip = new Path2D.Double();
							tip.moveTo(x - half * 0.35, base - 58 * s * 0.65);
							tip.lineTo(x, base - 58 * s);
							tip.lineTo(x + half * 0.35, base - 58 * s * 0.65);
							tip.closePath();
							g.setColor(new Color(250, 252, 255));
							g.fill(tip);
						}
					}
					break;
				case PALMS:
					double topX = x + 12 * s;
					double topY = groundY - 130 * s;
					g.setColor(new Color(150, 110, 70));
					g.setStroke(new BasicStroke((float) (9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(new QuadCurve2D.Double(x, groundY, x + 22 * s, groundY - 70 * s, topX, topY));
					g.setColor(theme.near);
					g.setStroke(new BasicStroke((float) (8 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					double[] dx = { -62, -36, 0, 36, 62 };
					double[] dy = { 28, -6, -22, -6, 28 };
					for (int k = 0; k < dx.length; k++) {
						double ex = topX + dx[k] * s;
						double ey = topY + dy[k] * s;
						g.draw(new QuadCurve2D.Double(topX, topY, (topX + ex) / 2, Math.min(topY, ey) - 26 * s, ex, ey));
					}
					break;
				case CACTI:
					g.setColor(theme.near);
					g.setStroke(new BasicStroke((float) (22 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(new Line2D.Double(x, groundY, x, groundY - 90 * s));
					g.setStroke(new BasicStroke((float) (13 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					Path2D arms = new Path2D.Double();
					arms.moveTo(x, groundY - 42 * s);
					arms.lineTo(x - 26 * s, groundY - 42 * s);
					arms.lineTo(x - 26 * s, groundY - 70 * s);
					arms.moveTo(x, groundY - 56 * s);
					arms.lineTo(x + 24 * s, groundY - 56 * s);
					arms.lineTo(x + 24 * s, groundY - 80 * s);
					g.draw(arms);
					break;
				case LAMPS:
					g.setColor(new Color(36, 36, 52));
					g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(new Line2D.Double(x, groundY, x, groundY - 150));
					g.draw(new Line2D.Double(x, groundY - 150, x + 22, groundY - 150));
					g.setColor(new Color(255, 220, 130, 50));
					circle(g, x + 22, groundY - 144, 32);
					g.setColor(new Color(255, 236, 170));
					circle(g, x + 22, groundY - 144, 7);
					break;
				default:
					break;
				}
			});
		}
	}

	private void drawGround(Graphics2D g, double w, double h, double groundY, double camera) {
		g.setColor(theme.ground);
		g.fill(new Rectangle2D.Double(0, groundY, w, h - groundY));
		g.setColor(theme.groundEdge);
		g.fill(new Rectangle2D.Double(0, groundY, w, 6));

		if (theme == Theme.SPACE) {
			// A neon grid that scrolls under the runner.
			g.setColor(Draw.alpha(theme.groundEdge, 120));
			g.setStroke(new BasicStroke(2f));
			for (int k = 1; k <= 8; k++) {
				double y = groundY + (h - groundY) * k * k / 64.0;
				g.draw(new Line2D.Double(0, y, w, y));
			}
			double spacing = 90;
			for (double x = -wrap(camera, spacing) - spacing * 20; x < w + spacing * 20; x += spacing) {
				g.draw(new Line2D.Double(x, groundY, w / 2 + (x - w / 2) * 2.6, h));
			}
			return;
		}
		if (theme.farType == Theme.Far.CITY) {
			// Road markings.
			g.setColor(new Color(240, 210, 90));
			for (double x = -wrap(camera, 120); x < w; x += 120) {
				g.fill(new Rectangle2D.Double(x, groundY + 46, 60, 6));
			}
			return;
		}
		// Pebbles and grass marks that move with the ground, so running looks like running.
		g.setColor(Draw.alpha(Draw.mix(theme.ground, theme.groundEdge, 0.6), 200));
		double[][] rows = { { 24, 110, 34, 0 }, { 58, 170, 22, 50 }, { 100, 230, 14, 120 } };
		for (double[] row : rows) {
			for (double x = -wrap(camera + row[3], row[1]); x < w; x += row[1]) {
				g.fill(new Rectangle2D.Double(x, groundY + row[0], row[2], 4));
			}
		}
	}
}
