import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Plays one level. The characters to type stand in a row along the track; type the highlighted
 * one and the runner hops on to the next. The view scrolls with the runner, so a level can be any
 * length. All 100 levels use this class; what differs is the LevelDefinition.
 *
 * Extras: a streak counter that carries on between levels, a ghost of your fastest run, and on
 * the last level of each world a chaser instead of the timer.
 */
final class LevelScene extends Scene {
	enum Outcome { COMPLETE, TIME_UP, CAUGHT, GAME_OVER }

	/** Distance between two characters on the track (at normal text size). */
	static final double SPACING = 132;
	private static final double TILE = 98;
	/** Tile size for each text size setting. */
	private static final double[] ZOOM = { 1, 1.2, 1.42 };
	private static final double SHAKE_SECONDS = 0.35;
	private static final double STUMBLE_SECONDS = 0.45;
	private static final double HOP_SECONDS = 0.3;
	/** Result keys are ignored this long after a level ends, so fast typists do not skip the results by accident. */
	private static final double RESULT_KEY_DELAY = 0.35;
	/** A pause longer than this is not counted as the time a key took. */
	private static final double MAX_KEY_GAP = 5;
	/** The fire trail starts at this streak. */
	private static final int HOT_STREAK = 15;
	private static final Random RANDOM = new Random();
	private static final Color[] CONFETTI = { new Color(255, 196, 40), new Color(240, 70, 90), new Color(60, 170, 255),
			new Color(90, 210, 110), new Color(190, 110, 255), Color.WHITE };

	/** A spark, confetti piece or ember. x is along the track, y on the screen. */
	private static final class Particle {
		double x;
		double y;
		double vx;
		double vy;
		double age;
		final double life;
		final double size;
		final double gravity;
		final Color color;
		final boolean round;

		Particle(double x, double y, double vx, double vy, double life, double size, double gravity, Color color,
				boolean round) {
			this.x = x;
			this.y = y;
			this.vx = vx;
			this.vy = vy;
			this.life = life;
			this.size = size;
			this.gravity = gravity;
			this.color = color;
			this.round = round;
		}
	}

	/** Text that floats up from the runner, e.g. "20 in a row!". */
	private static final class Popup {
		final String text;
		final double x;
		double age;

		Popup(String text, double x) {
			this.text = text;
			this.x = x;
		}
	}

	private final LevelDefinition level;
	private final List<Character> keys;
	private final Scenery scenery;
	private final Outfit outfit;
	private final double zoom;
	private final double spacing;
	private final double tile;
	private final boolean timed;
	/** When your fastest run typed each key; null if there is none or ghosts are off. */
	private final double[] ghost;
	/** When this run typed each key. */
	private final double[] times;
	private final List<Particle> particles = new ArrayList<>();
	private final List<Popup> popups = new ArrayList<>();

	private int position;
	private int points;
	private int mistakes;
	private boolean started;
	private boolean paused;
	private double pauseTime;
	private boolean finished;
	private Outcome outcome;
	private double secondsLeft;
	private double elapsed;
	private double lastKeyAt;
	private int earned;
	private int stars;
	private int previousBest;
	private int accuracy;
	private int perMinute;
	private double finishedAt;
	private int starsSounded;
	private double ghostDifference;
	private List<Character> weakKeys = new ArrayList<>();

	private double runnerX;
	private double phase;
	private double lift;
	private double tilt;
	private double shake;
	private double stumble;
	private double hop = HOP_SECONDS;
	private Stickman.Pose pose = Stickman.Pose.RUN;
	private double poseTime;
	private double ghostX;
	private double ghostPhase;
	private double rowY = 264;
	private double groundY = 532;
	private double nextEmber;

	private final double chaseStart;
	private final double chaseSpeed;
	private double chaserX;
	private double nextHeartbeat;

	LevelScene(GameWindow window, GameState state, LevelDefinition level) {
		super(window, state);
		this.level = level;
		this.keys = level.generateKeys(RANDOM, state.isCoachOn() ? state.keyStats() : null);
		this.scenery = new Scenery(level.theme, RANDOM.nextLong());
		this.outfit = state.getOutfit();
		this.zoom = ZOOM[Math.max(0, Math.min(ZOOM.length - 1, state.getTextSize()))];
		this.spacing = SPACING * zoom;
		this.tile = TILE * zoom;
		this.timed = state.getDifficulty().timed && !level.boss;
		this.secondsLeft = level.expertSeconds;
		this.ghost = state.isGhostOn() ? state.ghost(level.number) : null;
		this.times = new double[keys.size()];
		this.chaseStart = -LevelDefinition.CHASE_HEAD_START * spacing;
		this.chaseSpeed = level.chaseKeysPerSecond(state.getDifficulty()) * spacing;
		this.chaserX = chaseStart;
	}

	/** Where the character with this index stands on the track. */
	double keyX(int index) {
		return index * spacing;
	}

	private double finishX() {
		return keyX(keys.size()) + 20;
	}

	@Override
	void onHide() {
		state.saveNow(); // key statistics
	}

	// ---- Input ---------------------------------------------------------------------------------

	void pause() {
		if (paused || finished) {
			return;
		}
		paused = true;
		pauseTime = 0;
		buttons.add(new Button("Resume", "Esc", this::resume));
		buttons.add(new Button("Restart", null, this::retry));
		buttons.add(new Button("Level select", null, window::showLevelSelect));
		focus = 0;
	}

	boolean isPaused() {
		return paused;
	}

	private void resume() {
		paused = false;
		buttons.clear();
		focus = -1;
	}

	@Override
	boolean keyPressed(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
			if (finished) {
				window.showLevelSelect();
			} else if (paused) {
				resume();
			} else {
				pause();
			}
			return true;
		}
		if (paused) {
			return navigateButtons(e);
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
		if (paused || finished || c < ' ' || c == 127 || c == KeyEvent.CHAR_UNDEFINED) {
			return true;
		}
		if (c == keys.get(position)) {
			correctKey(c);
		} else {
			wrongKey();
		}
		return true;
	}

	private void correctKey(char c) {
		started = true;
		double gap = elapsed - lastKeyAt;
		state.keyStats().hit(c, position == 0 || gap > MAX_KEY_GAP ? -1 : gap);
		lastKeyAt = elapsed;
		times[position] = elapsed;
		burst(position);
		position++;
		points++;
		hop = 0;
		int streak = state.addToStreak();
		window.sfx(Sfx.TICK, 1 + Math.min(streak, 40) * 0.012);
		if (streak % 10 == 0) {
			popups.add(new Popup(streak + " in a row!", runnerX));
			window.sfx(Sfx.STREAK);
		}
		if (streak >= 20) {
			earn(Achievement.ON_FIRE);
		}
		if (streak >= 50) {
			earn(Achievement.UNSTOPPABLE);
		}
		if (streak >= 100) {
			earn(Achievement.MACHINE);
		}
		if (position == keys.size()) {
			complete();
		}
	}

	private void wrongKey() {
		state.keyStats().miss(keys.get(position));
		state.breakStreak();
		points--;
		mistakes++;
		shake = SHAKE_SECONDS;
		stumble = STUMBLE_SECONDS;
		window.sfx(Sfx.MISS);
		loseLife(null);
	}

	/**
	 * Takes a life if the difficulty uses lives. Ends the level when that was the last one;
	 * otherwise ends it with ifSurvived (null: the level goes on).
	 */
	private void loseLife(Outcome ifSurvived) {
		if (state.loseLife()) {
			finish(Outcome.GAME_OVER);
		} else if (ifSurvived != null) {
			finish(ifSurvived);
		}
	}

	private void complete() {
		earned = Math.max(points, 0);
		stars = mistakes == 0 ? 3 : mistakes <= 2 ? 2 : 1;
		previousBest = state.bestScore(level.number);
		boolean firstTime = !state.isCompleted(level.number);
		state.completeLevel(level.number, earned, stars);
		accuracy = (int) Math.round(100.0 * position / (position + mistakes));
		// Speed counts the keys after the first one, since the clock starts with the first key.
		perMinute = elapsed >= 0.5 ? (int) Math.round((position - 1) * 60 / elapsed) : 0;
		state.recordRun(perMinute, accuracy);
		if (ghost != null) {
			ghostDifference = ghost[ghost.length - 1] - elapsed;
		}
		state.offerGhost(level.number, times);
		weakKeys = state.isCoachOn() ? state.keyStats().weakest(3) : new ArrayList<Character>();
		finish(Outcome.COMPLETE);
		window.sfx(firstTime && level.boss ? Sfx.FANFARE : Sfx.LEVEL_DONE);
		confetti();
		awardTrophies();
	}

	private void awardTrophies() {
		if (level.number == 1) {
			earn(Achievement.FIRST_STEPS);
		}
		if (mistakes == 0) {
			earn(Achievement.CLEAN_RUN);
		}
		if (level.stage == GameState.LEVELS_PER_WORLD) {
			earn(Achievement.WORLD_TRAVELLER);
		}
		if (state.isCompleted(50)) {
			earn(Achievement.HALFWAY);
		}
		if (state.isCompleted(GameState.LEVEL_COUNT)) {
			earn(Achievement.CHAMPION);
		}
		boolean flawless = true;
		int first = GameState.firstLevelOf(level.world);
		for (int n = first; n < first + GameState.LEVELS_PER_WORLD; n++) {
			flawless &= state.bestStars(n) == GameState.MAX_STARS;
		}
		if (flawless) {
			earn(Achievement.FLAWLESS_WORLD);
		}
		if (perMinute >= 120) {
			earn(Achievement.QUICK_FINGERS);
		}
		if (perMinute >= 200) {
			earn(Achievement.LIGHTNING);
		}
		if (level.boss) {
			earn(Achievement.ESCAPE_ARTIST);
			if (state.getDifficulty() == Difficulty.EXPERT) {
				earn(Achievement.EXPERT_ESCAPE);
			}
			boolean all = true;
			for (int w = 1; w <= GameState.WORLDS; w++) {
				all &= state.isCompleted(w * GameState.LEVELS_PER_WORLD);
			}
			if (all) {
				earn(Achievement.UNTOUCHABLE);
			}
		}
		if (ghost != null && ghostDifference > 0) {
			earn(Achievement.BEAT_YOURSELF);
		}
		if (state.totalStars() >= 100) {
			earn(Achievement.STAR_COLLECTOR);
		}
		if (state.totalStars() >= GameState.LEVEL_COUNT * GameState.MAX_STARS) {
			earn(Achievement.ALL_THE_STARS);
		}
		if (state.keyStats().totalHits() >= 5000) {
			earn(Achievement.MARATHON);
		}
	}

	private void earn(Achievement achievement) {
		if (state.unlock(achievement)) {
			window.announce(achievement);
		}
	}

	private void finish(Outcome result) {
		finished = true;
		outcome = result;
		finishedAt = time;
		state.saveNow();
		buttons.clear();
		switch (result) {
		case COMPLETE:
			if (level.number < GameState.LEVEL_COUNT) {
				buttons.add(new Button("Next level", "Enter", () -> window.startLevel(level.number + 1)));
			}
			buttons.add(new Button("Retry", "R", this::retry));
			break;
		case TIME_UP:
		case CAUGHT:
			window.sfx(Sfx.FAIL);
			buttons.add(new Button("Retry", "Enter", this::retry));
			break;
		default:
			window.sfx(Sfx.GAME_OVER);
			buttons.add(new Button("Restart world", "Enter", () -> window.startLevel(state.nextLevel())));
			break;
		}
		buttons.add(new Button("Levels", "Esc", window::showLevelSelect));
		focus = 0;
	}

	private void retry() {
		window.startLevel(level.number);
	}

	// ---- Effects -------------------------------------------------------------------------------

	/** Sparks fly from a tile when you type it. */
	private void burst(int index) {
		double x = keyX(index);
		Color[] colours = { level.theme.accent, Draw.GOLD, Color.WHITE, Draw.GREEN };
		for (int k = 0; k < 16; k++) {
			double angle = RANDOM.nextDouble() * Math.PI * 2;
			double speed = 150 + RANDOM.nextDouble() * 270;
			particles.add(new Particle(x, rowY, Math.cos(angle) * speed, Math.sin(angle) * speed - 150,
					0.5 + RANDOM.nextDouble() * 0.4, 5 + RANDOM.nextDouble() * 6, 900, colours[k % colours.length],
					k % 2 == 0));
		}
	}

	/** Confetti rains over the finish. */
	private void confetti() {
		double x = finishX();
		for (int k = 0; k < 90; k++) {
			particles.add(new Particle(x - 380 + RANDOM.nextDouble() * 520, groundY - 420 - RANDOM.nextDouble() * 140,
					(RANDOM.nextDouble() - 0.5) * 220, -RANDOM.nextDouble() * 150, 2 + RANDOM.nextDouble() * 1.2,
					7 + RANDOM.nextDouble() * 5, 260, CONFETTI[k % CONFETTI.length], false));
		}
	}

	// ---- Animation -----------------------------------------------------------------------------

	@Override
	void update(double dt) {
		if (paused) {
			pauseTime += dt;
			return;
		}
		super.update(dt);
		poseTime += dt;
		if (started && !finished) {
			elapsed += dt;
			if (timed) {
				secondsLeft -= dt;
				if (secondsLeft <= 0) {
					secondsLeft = 0;
					loseLife(Outcome.TIME_UP);
				}
			}
			if (level.boss && !finished) {
				chase(dt);
			}
		}

		double target = outcome == Outcome.COMPLETE ? finishX() : keyX(Math.min(position, keys.size() - 1));
		double gap = target - runnerX;
		boolean arrived = Math.abs(gap) <= 0.5;
		if (!arrived) {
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
		moveGhost(dt);

		hop += dt;
		lift = hop < HOP_SECONDS ? Math.sin(Math.PI * hop / HOP_SECONDS) * 30 : 0;
		if (outcome == Outcome.COMPLETE && arrived) {
			lift = Math.abs(Math.sin((time - finishedAt) * 7)) * 24;
		}
		stumble = Math.max(0, stumble - dt);
		tilt = stumble > 0 ? 0.28 * Math.sin(Math.PI * (1 - stumble / STUMBLE_SECONDS)) : 0;
		Stickman.Pose next;
		if (outcome == Outcome.COMPLETE) {
			next = arrived ? Stickman.Pose.CHEER : Stickman.Pose.RUN;
		} else if (outcome == Outcome.GAME_OVER) {
			next = Stickman.Pose.SLUMP;
		} else if (finished) {
			next = Stickman.Pose.TIRED;
		} else {
			next = stumble > 0 ? Stickman.Pose.STUMBLE : Stickman.Pose.RUN;
		}
		if (next != pose) {
			pose = next;
			poseTime = 0;
		}
		shake = Math.max(0, shake - dt);

		// Stars on the results panel ring as they appear.
		while (outcome == Outcome.COMPLETE && starsSounded < stars && time - finishedAt > 0.3 + starsSounded * 0.18) {
			window.sfx(Sfx.STAR, 1 + 0.12 * starsSounded);
			starsSounded++;
		}
		// A fire trail on a hot streak.
		nextEmber -= dt;
		if (!finished && state.streak() >= HOT_STREAK && nextEmber <= 0) {
			nextEmber = 0.03;
			particles.add(new Particle(runnerX - 18 + RANDOM.nextDouble() * 16, groundY - 12 - RANDOM.nextDouble() * 50,
					-30 - RANDOM.nextDouble() * 60, -40 - RANDOM.nextDouble() * 60, 0.5, 6 + RANDOM.nextDouble() * 6,
					-120, RANDOM.nextBoolean() ? new Color(255, 150, 30) : new Color(255, 220, 90), true));
		}
		for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
			Particle p = it.next();
			p.age += dt;
			p.x += p.vx * dt;
			p.y += p.vy * dt;
			p.vy += p.gravity * dt;
			if (p.age >= p.life) {
				it.remove();
			}
		}
		for (Iterator<Popup> it = popups.iterator(); it.hasNext();) {
			Popup p = it.next();
			p.age += dt;
			if (p.age > 1.3) {
				it.remove();
			}
		}
	}

	/** The chaser runs at a steady speed; if it reaches the runner, the level is lost. */
	private void chase(double dt) {
		chaserX += chaseSpeed * dt;
		double distance = runnerX - chaserX;
		if (distance <= 18) {
			chaserX = runnerX - 18;
			loseLife(Outcome.CAUGHT); // on Beginner there is no life to lose, but caught is still caught
			return;
		}
		nextHeartbeat -= dt;
		if (distance < spacing * 1.6 && nextHeartbeat <= 0) {
			window.sfx(Sfx.HEARTBEAT);
			nextHeartbeat = 0.75;
		}
	}

	/** The ghost runs where your fastest run was at this moment. */
	private void moveGhost(double dt) {
		if (ghost == null) {
			return;
		}
		int typed = 0;
		if (started) {
			while (typed < ghost.length && ghost[typed] <= elapsed) {
				typed++;
			}
		}
		double target = typed >= keys.size() ? finishX() : keyX(typed);
		double gap = target - ghostX;
		if (Math.abs(gap) > 0.5) {
			double step = Math.max(260 * dt, Math.abs(gap) * Math.min(1, dt * 7));
			ghostX += Math.signum(gap) * Math.min(step, Math.abs(gap));
			ghostPhase += dt * 17;
		} else {
			ghostX = target;
			ghostPhase += dt * 8;
		}
	}

	/** 0 when the chaser is at its starting distance or further, 1 when it is at the runner. */
	private double danger() {
		double distance = runnerX - chaserX;
		return Math.max(0, Math.min(1, 1 - distance / (LevelDefinition.CHASE_HEAD_START * spacing)));
	}

	@Override
	Theme ambience() {
		return level.theme;
	}

	// ---- Drawing -------------------------------------------------------------------------------

	@Override
	void paint(Graphics2D g, double w, double h) {
		groundY = Math.round(h * 0.74);
		rowY = groundY - 268 - (zoom - 1) * 40;
		double camera = runnerX - w * 0.34;
		scenery.draw(g, w, h, groundY, camera, time);

		Graphics2D field = (Graphics2D) g.create();
		try {
			if (shake > 0) {
				double k = shake / SHAKE_SECONDS;
				field.translate(Math.sin(time * 90) * 12 * k, Math.cos(time * 71) * 7 * k);
			}
			if (!paused && Draw.isHighContrast()) {
				field.setColor(new Color(0, 0, 0, 150));
				field.fill(new Rectangle2D.Double(-20, rowY - tile * 0.85, w + 40, tile * 1.7));
			}
			drawTrack(field, w, camera);
			if (level.boss) {
				Chaser.draw(field, level.theme, chaserX - camera, groundY, chaserX - chaseStart, time);
			}
			if (!paused) {
				drawTiles(field, w, camera);
			}
			if (ghost != null) {
				drawGhost(field, camera);
			}
			Stickman.draw(field, runnerX - camera, groundY, 1.4, phase, lift, tilt, level.theme.dark, pose, poseTime,
					outfit);
			if (!paused) {
				drawParticles(field, camera);
			}
		} finally {
			field.dispose();
		}
		if (level.boss && started && !finished && danger() > 0.55) {
			// The edges glow red while the chaser is close.
			int a = (int) (60 + 60 * Math.sin(time * 9));
			g.setColor(Draw.alpha(Draw.RED, (int) (a * (danger() - 0.55) / 0.45)));
			g.setStroke(new BasicStroke(40f));
			g.draw(new Rectangle2D.Double(0, 0, w, h));
		}
		drawHud(g, w, h);
		if (!paused) {
			drawPopups(g, w);
		}
		if (shake > 0) {
			g.setColor(Draw.alpha(Draw.RED, (int) (170 * shake / SHAKE_SECONDS)));
			g.setStroke(new BasicStroke(28f));
			g.draw(new Rectangle2D.Double(0, 0, w, h));
		}
		if (paused) {
			drawPauseMenu(g, w, h);
		} else if (finished) {
			drawResults(g, w, h);
		}
	}

	private void drawTrack(Graphics2D g, double w, double camera) {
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

	private void drawTiles(Graphics2D g, double w, double camera) {
		boolean contrast = Draw.isHighContrast();
		for (int i = 0; i < keys.size(); i++) {
			double x = keyX(i) - camera;
			if (x < -tile * 1.3 || x > w + tile * 1.3) {
				continue;
			}
			boolean done = i < position;
			boolean current = i == position && !finished;
			double size = current ? tile * 1.22 + Math.sin(time * 6) * 3 : done ? tile * 0.78 : tile;
			double y = rowY + (current ? Math.sin(time * 4) * 5 : 0) + (done ? 16 : 0);
			if (current && shake > 0) {
				x += Math.sin(time * 70) * 9 * shake / SHAKE_SECONDS;
			}
			double left = x - size / 2;
			double top = y - size / 2;
			double arc = 22 * zoom;
			Draw.panel(g, left + 3, top + 7, size, size, arc, new Color(0, 0, 0, 65));
			Color fill = done ? Draw.GREEN : current ? (contrast ? Draw.YELLOW : Color.WHITE)
					: contrast ? Color.WHITE : Draw.SOFT_WHITE;
			Draw.panel(g, left, top, size, size, arc, fill);
			if (current) {
				Draw.outline(g, left, top, size, size, arc, shake > 0 ? Draw.RED : contrast ? Color.BLACK : level.theme.accent,
						contrast ? 7f : 5f);
				// A pointer from the tile down to the runner.
				Path2D pointer = new Path2D.Double();
				pointer.moveTo(x - 12, top + size + 10);
				pointer.lineTo(x + 12, top + size + 10);
				pointer.lineTo(x, top + size + 24);
				pointer.closePath();
				g.setColor(contrast ? Draw.YELLOW : level.theme.accent);
				g.fill(pointer);
				String modifier = level.modifier(keys.get(i));
				if (modifier != null) {
					g.setFont(Draw.bold(18 * Math.sqrt(zoom)));
					double sw = Draw.width(g, modifier) + 22;
					double sh = 28 * Math.sqrt(zoom);
					Draw.panel(g, x - sw / 2, top - sh - 10, sw, sh, sh / 2, Draw.CHIP);
					g.setColor(Color.WHITE);
					Draw.middle(g, modifier, x, top - 10 - sh / 2);
				}
			}
			g.setColor(done ? Color.WHITE : Draw.INK);
			g.setFont(Draw.mono(size * 0.64));
			Draw.middle(g, String.valueOf(keys.get(i)), x, y);
			if (done && contrast) {
				Draw.check(g, left + size - 14, top + 14, 16, Color.WHITE);
			}
		}
	}

	private void drawGhost(Graphics2D g, double camera) {
		Graphics2D faded = (Graphics2D) g.create();
		try {
			faded.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.38f));
			boolean done = ghostX >= finishX() - 0.5;
			Stickman.draw(faded, ghostX - camera, groundY, 1.4, ghostPhase, done ? Math.abs(Math.sin(time * 7)) * 20 : 0,
					0, level.theme.dark, done ? Stickman.Pose.CHEER : Stickman.Pose.RUN, time, outfit);
		} finally {
			faded.dispose();
		}
		g.setFont(Draw.bold(17));
		g.setColor(new Color(255, 255, 255, 190));
		Draw.centered(g, "your best", ghostX - camera, groundY + 48);
	}

	private void drawParticles(Graphics2D g, double camera) {
		for (Particle p : particles) {
			double fade = 1 - p.age / p.life;
			g.setColor(Draw.alpha(p.color, (int) (255 * Math.min(1, fade * 1.5))));
			double s = p.size * (p.gravity < 0 ? fade : 1);
			if (p.round) {
				g.fill(new Ellipse2D.Double(p.x - camera - s / 2, p.y - s / 2, s, s));
			} else {
				g.fill(new Rectangle2D.Double(p.x - camera - s / 2, p.y - s / 2, s, s * 0.6));
			}
		}
	}

	/** Streak messages rise from under the top bar, between it and the characters. */
	private void drawPopups(Graphics2D g, double w) {
		g.setFont(Draw.heavy(34));
		for (Popup p : popups) {
			double rise = p.age * 30;
			int alpha = (int) (255 * Math.max(0, Math.min(1, (1.3 - p.age) / 0.4)));
			double grow = 1 + 0.25 * Math.max(0, 1 - p.age * 5);
			Graphics2D big = (Graphics2D) g.create();
			big.translate(w / 2, rowY - tile * 0.8 - 14 - rise);
			big.scale(grow, grow);
			double x = -Draw.width(big, p.text) / 2;
			big.setColor(new Color(0, 0, 0, alpha / 2));
			big.drawString(p.text, (float) (x + 3), 3f);
			big.setColor(Draw.alpha(Draw.GOLD, alpha));
			big.drawString(p.text, (float) x, 0f);
			big.dispose();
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
		g.setColor(level.boss ? Draw.GOLD : new Color(220, 225, 235));
		g.drawString(level.boss ? "Boss level  \u00b7  " + keys.size() + " characters"
				: level.worldName + "  \u00b7  " + keys.size() + " characters", 46f, 92f);
		if (lives) {
			int left = outcome == Outcome.GAME_OVER ? 0 : state.getLives();
			for (int i = 0; i < GameState.MAX_LIVES; i++) {
				Draw.heart(g, 62 + i * 42, 128, 34, i < left);
			}
		}

		if (timed) {
			// Middle: the clock on Expert.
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
		} else if (level.boss) {
			drawChaseMeter(g, w);
		}

		// Right: points and progress, and the streak under them.
		double rw = 230;
		Draw.panel(g, w - 24 - rw, 24, rw, 92, 30, Draw.CHIP);
		g.setFont(Draw.text(18));
		g.setColor(new Color(220, 225, 235));
		g.drawString("Points", (float) (w - rw), 54f);
		g.drawString(position + " / " + keys.size(), (float) (w - rw + 110), 54f);
		g.setFont(Draw.heavy(36));
		g.setColor(Color.WHITE);
		g.drawString(String.valueOf(points), (float) (w - rw), 100f);
		int streak = state.streak();
		if (streak >= 3) {
			double heat = Math.min(1, streak / 40.0);
			Draw.panel(g, w - 24 - rw, 126, rw, 52, 26, Draw.CHIP);
			Draw.flame(g, w - rw + 4, 170, 34, heat, time);
			g.setFont(Draw.bold(22));
			g.setColor(Draw.mix(Color.WHITE, new Color(255, 170, 60), heat));
			g.drawString(streak + " in a row", (float) (w - rw + 36), 160f);
		}

		// Bottom: a hint until the first key.
		if (!started && !finished && !paused) {
			String hint = level.boss ? "Boss level: the " + level.chaserName() + " starts with your first key. Run!"
					+ "   \u00b7   Esc: pause"
					: "Type the character in the highlighted box   \u00b7   Esc: pause";
			g.setFont(Draw.bold(22 * Math.sqrt(zoom)));
			double hw = Draw.width(g, hint) + 50;
			double hh = 52 * Math.sqrt(zoom);
			Draw.panel(g, w / 2 - hw / 2, h - 34 - hh, hw, hh, hh / 2, Draw.CHIP);
			g.setColor(Color.WHITE);
			Draw.middle(g, hint, w / 2, h - 34 - hh / 2);
		}
	}

	/** How close the chaser is: a bar that empties and turns red as it catches up. */
	private void drawChaseMeter(Graphics2D g, double w) {
		double cw = 340;
		double x = w / 2 - cw / 2;
		Draw.panel(g, x, 24, cw, 92, 30, Draw.CHIP);
		g.setFont(Draw.bold(20));
		g.setColor(Color.WHITE);
		String name = level.chaserName();
		Draw.centered(g, started ? "Keep ahead of the " + name + "!" : "Outrun the " + name + "!", w / 2, 56);
		double safe = 1 - danger();
		double bw = cw - 50;
		Draw.panel(g, x + 25, 72, bw, 22, 11, new Color(255, 255, 255, 50));
		Color bar = Draw.mix(Draw.RED, Draw.GREEN, safe);
		if (safe > 0.02) {
			Draw.panel(g, x + 25, 72, bw * safe, 22, 11, bar);
		}
	}

	private void drawPauseMenu(Graphics2D g, double w, double h) {
		double t = 1 - Math.pow(1 - Math.min(1, pauseTime / 0.18), 3);
		g.setColor(new Color(0, 0, 0, (int) (110 * t)));
		g.fill(new Rectangle2D.Double(0, 0, w, h));

		Color accent = Draw.isHighContrast() ? Draw.YELLOW : level.theme.accent;
		double bw = 220;
		double gap = 18;
		double pw = buttons.size() * (bw + gap) - gap + 80;
		double ph = 174;
		double px = (w - pw) / 2;
		double py = h * 0.38 - ph / 2 + 12 * (1 - t);
		Draw.panel(g, px, py, pw, ph, 40, Draw.isHighContrast() ? Color.BLACK : new Color(14, 18, 34, 235));
		Draw.outline(g, px, py, pw, ph, 40, Draw.alpha(accent, 200), 3f);

		g.setFont(Draw.heavy(46));
		double iconX = (w - Draw.width(g, "Paused") - 42) / 2;
		Draw.panel(g, iconX, py + 29, 9, 34, 6, accent);
		Draw.panel(g, iconX + 16, py + 29, 9, 34, 6, accent);
		g.setColor(Color.WHITE);
		Draw.centered(g, "Paused", w / 2 + 21, py + 63);
		for (int i = 0; i < buttons.size(); i++) {
			buttons.get(i).place(px + 40 + i * (bw + gap), py + 88, bw, 58);
		}
		drawButtons(g, accent);
	}

	private void drawResults(Graphics2D g, double w, double h) {
		double t = Math.min(1, (time - finishedAt) / 0.35);
		g.setColor(new Color(0, 0, 0, (int) (110 * t)));
		g.fill(new Rectangle2D.Double(0, 0, w, h));

		boolean complete = outcome == Outcome.COMPLETE;
		List<String> extra = new ArrayList<>();
		if (complete && ghost != null) {
			double diff = Math.abs(ghostDifference);
			extra.add(ghostDifference > 0.05 ? String.format("You beat your ghost by %.1f s!", diff)
					: ghostDifference < -0.05 ? String.format("Your ghost was %.1f s faster.", diff) : "A tie with your ghost!");
		}
		if (complete && !weakKeys.isEmpty()) {
			StringBuilder weak = new StringBuilder("The coach will give you more of:  ");
			for (char c : weakKeys) {
				weak.append(c).append("   ");
			}
			extra.add(weak.toString().trim());
		}
		double bw = 240;
		double gap = 18;
		double total = buttons.size() * bw + (buttons.size() - 1) * gap;
		double pw = Math.max(720, total + 80);
		double ph = complete ? 430 + extra.size() * 34 : 330;
		double px = w / 2 - pw / 2;
		double py = h * 0.47 - ph / 2 + (1 - t) * 40;
		Draw.panel(g, px, py, pw, ph, 40, new Color(14, 18, 34, 225));
		Draw.outline(g, px, py, pw, ph, 40, Draw.alpha(level.theme.accent, 200), 3f);

		String title;
		if (complete) {
			title = level.number == GameState.LEVEL_COUNT ? "You beat the game!"
					: level.boss ? "You outran the " + level.chaserName() + "!" : "Level complete!";
		} else if (outcome == Outcome.TIME_UP) {
			title = "Time's up!";
		} else if (outcome == Outcome.CAUGHT) {
			title = "Caught by the " + level.chaserName() + "!";
		} else {
			title = "Out of lives";
		}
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
			String best = earned > previousBest && previousBest > 0 ? "   \u00b7   new best!" : "";
			line(g, "Score " + earned + best, w / 2, lineY, true);
			line(g, "Accuracy " + accuracy + "%   \u00b7   " + perMinute + " characters a minute", w / 2, lineY + 36, false);
			for (int k = 0; k < extra.size(); k++) {
				line(g, extra.get(k), w / 2, lineY + 72 + k * 34, false);
			}
		} else if (outcome == Outcome.GAME_OVER) {
			line(g, "Back to the start of world " + GameState.worldOf(state.nextLevel()) + ".", w / 2, lineY, true);
			line(g, "Earlier worlds stay unlocked.", w / 2, lineY + 36, false);
		} else {
			boolean lives = state.getDifficulty().usesLives;
			line(g, lives ? "You lost a life. " + state.getLives() + " left." : "Have another go!", w / 2, lineY, true);
			line(g, outcome == Outcome.CAUGHT ? "Start fast and keep going: it never slows down."
					: "Try to keep a steady pace.", w / 2, lineY + 36, false);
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

	boolean hasGhost() {
		return ghost != null;
	}

	Stickman.Pose pose() {
		return pose;
	}
}
