import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

/** Every trophy, won or not yet, with what it takes to win it. */
final class TrophiesScene extends Scene {
	private static final int COLUMNS = 6;
	private final Button back;
	private Scenery scenery;
	private Theme theme = Theme.MEADOW;

	TrophiesScene(GameWindow window, GameState state) {
		super(window, state);
		back = new Button("Back", "Esc", window::showMenu);
		buttons.add(back);
		scenery = new Scenery(theme, 99);
	}

	@Override
	void onShow() {
		theme = currentTheme();
		scenery = new Scenery(theme, 99);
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
		g.drawString("Trophies", (float) left, (float) (py + 58));
		g.setFont(Draw.bold(24));
		g.setColor(Draw.GOLD);
		String count = state.achievementCount() + " of " + Achievement.values().length + " won";
		g.drawString(count, (float) (left + inner - Draw.width(g, count)), (float) (py + 56));

		Achievement[] all = Achievement.values();
		double gap = 14;
		double cw = (inner - gap * (COLUMNS - 1)) / COLUMNS;
		double chh = 150;
		for (int i = 0; i < all.length; i++) {
			double cx = left + (i % COLUMNS) * (cw + gap);
			double cy = py + 96 + (i / COLUMNS) * (chh + gap);
			drawTrophy(g, all[i], cx, cy, cw, chh, i);
		}

		back.place(left, py + ph - 70, 190, 52);
		drawButtons(g, theme.accent);
	}

	private void drawTrophy(Graphics2D g, Achievement a, double x, double y, double w, double h, int index) {
		boolean won = state.hasAchievement(a);
		Draw.panel(g, x, y, w, h, 24, won ? new Color(255, 214, 110, 46) : new Color(255, 255, 255, 18));
		if (won) {
			Draw.outline(g, x, y, w, h, 24, Draw.alpha(Draw.GOLD, 160), 2f);
		}
		double bob = won ? Math.sin(time * 2 + index) * 2 : 0;
		Draw.trophy(g, x + w / 2, y + 40 + bob, 46, won ? Draw.GOLD : new Color(255, 255, 255, 50),
				won ? new Color(150, 100, 0) : new Color(255, 255, 255, 90));
		if (!won) {
			Draw.lock(g, x + w / 2, y + 44, 18, new Color(255, 255, 255, 160));
		}
		double size = 19;
		g.setFont(Draw.bold(size));
		while (Draw.width(g, a.title) > w - 16 && size > 12) {
			size -= 1;
			g.setFont(Draw.bold(size));
		}
		g.setColor(won ? Color.WHITE : new Color(230, 232, 240));
		Draw.centered(g, a.title, x + w / 2, y + 90);
		g.setFont(Draw.text(14.5));
		g.setColor(new Color(205, 210, 222));
		List<String> lines = Draw.wrap(g, a.description, w - 18);
		for (int k = 0; k < lines.size() && k < 3; k++) {
			Draw.centered(g, lines.get(k), x + w / 2, y + 112 + k * 17);
		}
	}
}
