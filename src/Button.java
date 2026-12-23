import java.awt.Color;
import java.awt.Graphics2D;

/**
 * A button drawn by the game. Screens are painted rather than built from Swing widgets, so they
 * can scale to any screen size and sit on top of animated backgrounds.
 */
final class Button {
	String label;
	/** Keyboard shortcut shown on the right of the button, e.g. "Esc"; null for none. */
	final String key;
	final Runnable action;
	/** Shown as chosen, e.g. the current difficulty. */
	boolean selected;
	double x;
	double y;
	double w;
	double h;

	Button(String label, String key, Runnable action) {
		this.label = label;
		this.key = key;
		this.action = action;
	}

	void place(double x, double y, double w, double h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	boolean contains(double px, double py) {
		return w > 0 && px >= x && px <= x + w && py >= y && py <= y + h;
	}

	void draw(Graphics2D g, boolean focused, Color accent) {
		double arc = h * 0.5;
		Draw.panel(g, x + 2, y + 5, w, h, arc, new Color(0, 0, 0, 70));
		Draw.panel(g, x, y, w, h, arc, selected ? accent : focused ? Color.WHITE : Draw.SOFT_WHITE);
		if (focused) {
			Draw.outline(g, x, y, w, h, arc, selected ? Draw.INK : accent, 4f);
		}
		Color text = selected ? Color.WHITE : Draw.INK;
		double labelCenter = x + w / 2;
		if (key != null) {
			g.setFont(Draw.bold(h * 0.26));
			double chipW = Draw.width(g, key) + 16;
			double chipH = h * 0.42;
			double chipX = x + w - chipW - h * 0.25;
			Draw.panel(g, chipX, y + (h - chipH) / 2, chipW, chipH, 10,
					selected ? new Color(255, 255, 255, 70) : new Color(0, 0, 0, 30));
			g.setColor(text);
			Draw.middle(g, key, chipX + chipW / 2, y + h / 2);
			labelCenter = x + (chipX - x) / 2 + h * 0.1;
		}
		// Shrink the label if it would not fit next to the shortcut.
		double room = (key != null ? (labelCenter - x) * 2 : w) - h * 0.5;
		double size = h * 0.4;
		g.setFont(Draw.bold(size));
		while (Draw.width(g, label) > room && size > 12) {
			size -= 1;
			g.setFont(Draw.bold(size));
		}
		g.setColor(text);
		Draw.middle(g, label, labelCenter, y + h / 2);
	}
}
