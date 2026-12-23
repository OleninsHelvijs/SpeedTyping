import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Drawing helpers shared by every screen: fonts, text, panels and small icons. */
final class Draw {
	static final Color INK = new Color(30, 34, 48);
	static final Color GOLD = new Color(255, 196, 40);
	static final Color SOFT_WHITE = new Color(255, 255, 255, 215);
	static final Color YELLOW = new Color(250, 204, 40);

	// These change with the high-contrast setting (see setHighContrast).
	/** Dark see-through background for text, so it reads on any theme. */
	static Color CHIP = new Color(12, 16, 30, 175);
	/** Mistakes and danger. */
	static Color RED = new Color(228, 48, 64);
	/** Done and good. */
	static Color GREEN = new Color(64, 178, 88);
	private static boolean highContrast;

	private static final Set<String> FAMILIES = new HashSet<>(
			Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
	private static final Font UI = new Font(pick("Segoe UI", "Arial", Font.SANS_SERIF), Font.PLAIN, 12);
	private static final Font UI_BOLD = UI.deriveFont(Font.BOLD);
	private static final Font HEAVY = new Font(pick("Segoe UI Black", "Arial Black", "Segoe UI", "Arial", Font.SANS_SERIF),
			Font.BOLD, 12);
	private static final Font MONO = new Font(pick("Consolas", "DejaVu Sans Mono", "Liberation Mono", Font.MONOSPACED),
			Font.BOLD, 12);

	private Draw() {
	}

	/**
	 * High contrast: solid black panels, and blue and orange instead of green and red, so the
	 * colours can be told apart with the common kinds of colour blindness.
	 */
	static void setHighContrast(boolean on) {
		highContrast = on;
		CHIP = on ? new Color(0, 0, 0, 235) : new Color(12, 16, 30, 175);
		RED = on ? new Color(230, 120, 0) : new Color(228, 48, 64);
		GREEN = on ? new Color(0, 114, 178) : new Color(64, 178, 88);
	}

	static boolean isHighContrast() {
		return highContrast;
	}

	/** The first font family installed on this computer; the last name is the fallback. */
	private static String pick(String... names) {
		for (String name : names) {
			if (FAMILIES.contains(name)) {
				return name;
			}
		}
		return names[names.length - 1];
	}

	static Font text(double size) {
		return UI.deriveFont((float) size);
	}

	static Font bold(double size) {
		return UI_BOLD.deriveFont((float) size);
	}

	/** Big titles. */
	static Font heavy(double size) {
		return HEAVY.deriveFont((float) size);
	}

	/** The characters to type: monospaced so , . | and l 1 I are easy to tell apart. */
	static Font mono(double size) {
		return MONO.deriveFont((float) size);
	}

	static double width(Graphics2D g, String s) {
		return g.getFontMetrics().getStringBounds(s, g).getWidth();
	}

	/** Text centred on x, sitting on the baseline y. */
	static void centered(Graphics2D g, String s, double x, double baseline) {
		g.drawString(s, (float) (x - width(g, s) / 2), (float) baseline);
	}

	/** Text centred on the point (x, y), horizontally and vertically. */
	static void middle(Graphics2D g, String s, double x, double y) {
		FontMetrics fm = g.getFontMetrics();
		centered(g, s, x, y + (fm.getAscent() - fm.getDescent()) / 2.0);
	}

	/** Text with a soft dark shadow, readable on light and dark backgrounds. */
	static void shadowed(Graphics2D g, String s, double x, double baseline, Color color) {
		g.setColor(new Color(0, 0, 0, 110));
		g.drawString(s, (float) (x + 3), (float) (baseline + 3));
		g.setColor(color);
		g.drawString(s, (float) x, (float) baseline);
	}

	static void shadowedCentered(Graphics2D g, String s, double x, double baseline, Color color) {
		shadowed(g, s, x - width(g, s) / 2, baseline, color);
	}

	static void panel(Graphics2D g, double x, double y, double w, double h, double arc, Color fill) {
		g.setColor(fill);
		g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
	}

	static void outline(Graphics2D g, double x, double y, double w, double h, double arc, Color color, float width) {
		g.setColor(color);
		g.setStroke(new BasicStroke(width));
		g.draw(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
	}

	/** Splits text into lines that fit maxWidth with the current font. */
	static List<String> wrap(Graphics2D g, String text, double maxWidth) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String candidate = line.length() == 0 ? word : line + " " + word;
			if (width(g, candidate) > maxWidth && line.length() > 0) {
				lines.add(line.toString());
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(candidate);
			}
		}
		if (line.length() > 0) {
			lines.add(line.toString());
		}
		return lines;
	}

	static void heart(Graphics2D g, double cx, double cy, double size, boolean full) {
		double s = size;
		Path2D p = new Path2D.Double();
		p.moveTo(cx, cy + 0.42 * s);
		p.curveTo(cx - 0.62 * s, cy + 0.02 * s, cx - 0.5 * s, cy - 0.52 * s, cx, cy - 0.2 * s);
		p.curveTo(cx + 0.5 * s, cy - 0.52 * s, cx + 0.62 * s, cy + 0.02 * s, cx, cy + 0.42 * s);
		p.closePath();
		g.setColor(full ? RED : new Color(255, 255, 255, 60));
		g.fill(p);
		g.setColor(full ? new Color(120, 10, 30) : new Color(255, 255, 255, 150));
		g.setStroke(new BasicStroke((float) Math.max(1.5, s * 0.07)));
		g.draw(p);
	}

	static void star(Graphics2D g, double cx, double cy, double r, boolean full) {
		Path2D p = new Path2D.Double();
		for (int i = 0; i < 10; i++) {
			double radius = i % 2 == 0 ? r : r * 0.45;
			double angle = -Math.PI / 2 + i * Math.PI / 5;
			double x = cx + Math.cos(angle) * radius;
			double y = cy + Math.sin(angle) * radius;
			if (i == 0) {
				p.moveTo(x, y);
			} else {
				p.lineTo(x, y);
			}
		}
		p.closePath();
		g.setColor(full ? GOLD : new Color(255, 255, 255, 50));
		g.fill(p);
		g.setColor(full ? new Color(170, 110, 0) : new Color(150, 156, 170));
		g.setStroke(new BasicStroke((float) Math.max(1.5, r * 0.1), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(p);
	}

	static void lock(Graphics2D g, double cx, double cy, double size, Color color) {
		g.setColor(color);
		g.fill(new RoundRectangle2D.Double(cx - size * 0.5, cy - size * 0.1, size, size * 0.75, size * 0.2, size * 0.2));
		g.setStroke(new BasicStroke((float) (size * 0.14)));
		g.draw(new Arc2D.Double(cx - size * 0.32, cy - size * 0.6, size * 0.64, size * 0.9, 0, 180, Arc2D.OPEN));
	}

	/** A trophy cup. */
	static void trophy(Graphics2D g, double cx, double cy, double size, Color color, Color edge) {
		double s = size;
		Path2D cup = new Path2D.Double();
		cup.moveTo(cx - 0.36 * s, cy - 0.42 * s);
		cup.lineTo(cx + 0.36 * s, cy - 0.42 * s);
		cup.curveTo(cx + 0.36 * s, cy + 0.02 * s, cx + 0.18 * s, cy + 0.16 * s, cx + 0.06 * s, cy + 0.18 * s);
		cup.lineTo(cx + 0.06 * s, cy + 0.32 * s);
		cup.lineTo(cx + 0.24 * s, cy + 0.42 * s);
		cup.lineTo(cx - 0.24 * s, cy + 0.42 * s);
		cup.lineTo(cx - 0.06 * s, cy + 0.32 * s);
		cup.lineTo(cx - 0.06 * s, cy + 0.18 * s);
		cup.curveTo(cx - 0.18 * s, cy + 0.16 * s, cx - 0.36 * s, cy + 0.02 * s, cx - 0.36 * s, cy - 0.42 * s);
		cup.closePath();
		g.setStroke(new BasicStroke((float) Math.max(2, s * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(color);
		g.draw(new Arc2D.Double(cx - 0.52 * s, cy - 0.36 * s, 0.34 * s, 0.34 * s, 90, 180, Arc2D.OPEN));
		g.draw(new Arc2D.Double(cx + 0.18 * s, cy - 0.36 * s, 0.34 * s, 0.34 * s, 270, 180, Arc2D.OPEN));
		g.fill(cup);
		g.setColor(edge);
		g.setStroke(new BasicStroke((float) Math.max(1.2, s * 0.04), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(cup);
	}

	/** A flame, for the streak counter. heat 0 is a small yellow flame, 1 a big red one. */
	static void flame(Graphics2D g, double cx, double bottom, double size, double heat, double time) {
		double flicker = 1 + 0.08 * Math.sin(time * 23) + 0.05 * Math.sin(time * 37);
		double h = size * (0.8 + 0.4 * heat) * flicker;
		double w = size * 0.62;
		Path2D outer = new Path2D.Double();
		outer.moveTo(cx, bottom);
		outer.curveTo(cx - w, bottom, cx - w * 0.7, bottom - h * 0.55, cx - w * 0.1, bottom - h);
		outer.curveTo(cx + w * 0.1, bottom - h * 0.6, cx + w * 0.9, bottom - h * 0.55, cx + w * 0.5, bottom - h * 0.2);
		outer.curveTo(cx + w * 0.4, bottom - h * 0.05, cx + w * 0.2, bottom, cx, bottom);
		outer.closePath();
		g.setColor(mix(new Color(255, 190, 40), new Color(240, 60, 30), heat));
		g.fill(outer);
		Path2D inner = new Path2D.Double();
		inner.moveTo(cx, bottom);
		inner.curveTo(cx - w * 0.45, bottom, cx - w * 0.3, bottom - h * 0.35, cx, bottom - h * 0.55);
		inner.curveTo(cx + w * 0.35, bottom - h * 0.3, cx + w * 0.35, bottom, cx, bottom);
		inner.closePath();
		g.setColor(new Color(255, 240, 160));
		g.fill(inner);
	}

	/** A tick mark. */
	static void check(Graphics2D g, double cx, double cy, double size, Color color) {
		Path2D p = new Path2D.Double();
		p.moveTo(cx - size * 0.4, cy);
		p.lineTo(cx - size * 0.1, cy + size * 0.3);
		p.lineTo(cx + size * 0.45, cy - size * 0.35);
		g.setColor(color);
		g.setStroke(new BasicStroke((float) (size * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(p);
	}

	static Color alpha(Color c, int a) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
	}

	static Color mix(Color a, Color b, double t) {
		return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
				(int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
				(int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}
}
