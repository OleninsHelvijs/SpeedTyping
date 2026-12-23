import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/**
 * Dress the runner: a colour, a hat, something for the neck and the back. Up and Down pick the
 * row, Left and Right try items on. Items unlock with stars; locked ones can be tried on to see
 * them, but are not kept.
 */
final class WardrobeScene extends Scene {
	private static final Outfit.Slot[] SLOTS = Outfit.Slot.values();

	private final Button[] previous = new Button[SLOTS.length];
	private final Button[] next = new Button[SLOTS.length];
	private final Button back;
	/** The item shown in each row (may be locked). */
	private final int[] shown = new int[SLOTS.length];
	private int row;
	private Scenery scenery;
	private Theme theme = Theme.MEADOW;
	private double phase;

	WardrobeScene(GameWindow window, GameState state) {
		super(window, state);
		for (int r = 0; r < SLOTS.length; r++) {
			final int slot = r;
			previous[r] = new Button("<", null, () -> cycle(slot, -1));
			next[r] = new Button(">", null, () -> cycle(slot, 1));
			buttons.add(previous[r]);
			buttons.add(next[r]);
		}
		back = new Button("Back", "Esc", window::showMenu);
		buttons.add(back);
		scenery = new Scenery(theme, 55);
	}

	@Override
	void onShow() {
		theme = currentTheme();
		scenery = new Scenery(theme, 55);
		Outfit worn = state.getOutfit();
		for (int r = 0; r < SLOTS.length; r++) {
			shown[r] = worn.get(SLOTS[r]);
		}
		row = 0;
		focus = -1;
	}

	/** Shows the next or previous item in a row, and wears it if it is unlocked. */
	private void cycle(int slotRow, int direction) {
		row = slotRow;
		Outfit.Slot slot = SLOTS[slotRow];
		int count = slot.items.length;
		shown[slotRow] = (shown[slotRow] + direction + count) % count;
		if (state.wear(slot, shown[slotRow])) {
			window.sfx(Sfx.SELECT);
		} else {
			window.sfx(Sfx.LOCKED);
		}
	}

	@Override
	protected void press(Button button) {
		button.action.run(); // cycle plays its own sound
	}

	@Override
	boolean keyPressed(KeyEvent e) {
		switch (e.getKeyCode()) {
		case KeyEvent.VK_ESCAPE:
		case KeyEvent.VK_BACK_SPACE:
			window.showMenu();
			return true;
		case KeyEvent.VK_UP:
			row = (row + SLOTS.length - 1) % SLOTS.length;
			window.sfx(Sfx.MOVE);
			return true;
		case KeyEvent.VK_DOWN:
			row = (row + 1) % SLOTS.length;
			window.sfx(Sfx.MOVE);
			return true;
		case KeyEvent.VK_LEFT:
			cycle(row, -1);
			return true;
		case KeyEvent.VK_RIGHT:
			cycle(row, 1);
			return true;
		default:
			return false;
		}
	}

	@Override
	void update(double dt) {
		super.update(dt);
		phase += dt * (cheering() ? 0 : 13);
	}

	/** The runner cheers for a moment every few seconds. */
	private boolean cheering() {
		return time % 6 > 4.6;
	}

	@Override
	Theme ambience() {
		return theme;
	}

	/** What the runner wears in the preview: the items shown, locked or not. */
	Outfit preview() {
		return new Outfit(shown[0], shown[1], shown[2], shown[3]);
	}

	@Override
	void paint(Graphics2D g, double w, double h) {
		double groundY = Math.round(h * 0.8);
		scenery.draw(g, w, h, groundY, time * 120, time);
		double lift = cheering() ? Math.abs(Math.sin(time * 7)) * 30 : 0;
		Stickman.draw(g, w * 0.25, groundY, 3.2, phase, lift, 0, theme.dark,
				cheering() ? Stickman.Pose.CHEER : Stickman.Pose.RUN, time, preview());

		double px = w * 0.48;
		double pw = w - px - 30;
		double py = 30;
		double ph = h - 60;
		Draw.panel(g, px, py, pw, ph, 40, Draw.CHIP);
		double left = px + 36;
		double inner = pw - 72;
		g.setFont(Draw.heavy(40));
		g.setColor(Color.WHITE);
		g.drawString("Wardrobe", (float) left, (float) (py + 58));
		int stars = state.totalStars();
		g.setFont(Draw.bold(22));
		String have = stars + " stars";
		double sx = left + inner - Draw.width(g, have);
		Draw.star(g, sx - 20, py + 50, 13, true);
		g.setColor(Draw.GOLD);
		g.drawString(have, (float) sx, (float) (py + 58));
		g.setFont(Draw.text(18));
		g.setColor(new Color(215, 220, 232));
		g.drawString("Up and Down pick a row, Left and Right try things on.", (float) left, (float) (py + 92));

		for (int r = 0; r < SLOTS.length; r++) {
			drawRow(g, r, left, py + 124 + r * 112, inner);
		}
		back.place(left, py + ph - 72, 190, 52);
		drawButtons(g, theme.accent);
	}

	private void drawRow(Graphics2D g, int r, double x, double y, double w) {
		Outfit.Slot slot = SLOTS[r];
		int item = shown[r];
		boolean unlocked = state.isUnlocked(slot, item);
		g.setFont(Draw.bold(22));
		g.setColor(new Color(255, 214, 110));
		g.drawString(slot.label, (float) x, (float) (y + 20));

		double top = y + 32;
		double bh = 62;
		previous[r].place(x, top, bh, bh);
		next[r].place(x + w - bh, top, bh, bh);
		double cx = x + bh + 14;
		double cw = w - 2 * (bh + 14);
		Draw.panel(g, cx, top, cw, bh, 24, unlocked ? new Color(255, 255, 255, 235) : new Color(40, 44, 64, 230));
		if (r == row) {
			Draw.outline(g, cx, top, cw, bh, 24, theme.accent, 4f);
		}
		g.setFont(Draw.heavy(26));
		g.setColor(unlocked ? Draw.INK : new Color(255, 255, 255, 170));
		String name = slot.items[item];
		Draw.middle(g, name, cx + cw / 2, top + (unlocked ? bh / 2 : bh * 0.36));
		if (!unlocked) {
			g.setFont(Draw.text(17));
			g.setColor(new Color(255, 214, 110));
			Draw.middle(g, "needs " + slot.cost[item] + " stars", cx + cw / 2, top + bh * 0.74);
			Draw.lock(g, cx + 30, top + bh / 2 + 2, 20, new Color(255, 255, 255, 160));
		} else if (state.getOutfit().get(slot) == item && item != 0) {
			Draw.check(g, cx + 30, top + bh / 2, 22, Draw.GREEN);
		}
		g.setFont(Draw.text(15));
		g.setColor(new Color(205, 210, 222));
		g.drawString((item + 1) + " / " + slot.items.length, (float) (cx + cw - 52), (float) (top + bh - 10));
	}
}
