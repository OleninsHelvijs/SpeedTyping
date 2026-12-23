import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * The running stick figure under the keys. It is drawn in code (no picture) and its arms and legs
 * swing all the time. When moveTo is called it runs smoothly to the new spot instead of jumping,
 * and runs faster while it is catching up.
 */
class StickmanRunner extends JComponent {
	private static final long serialVersionUID = 1L;

	static final int SIZE = 100;
	private static final int FRAME_MS = 30;
	/** How far the run cycle moves each frame (radians); doubled while moving to a new key. */
	private static final double STRIDE = 0.25;
	private static final int MIN_GLIDE = 10;

	private static final Color LINE_COLOR = Color.BLACK;
	private static final Color OUTLINE_COLOR = new Color(255, 255, 255, 200);
	private static final Stroke LINE = new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke OUTLINE = new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	// Body measurements, in pixels, for a figure facing right.
	private static final double HIP_X = 46;
	private static final double HIP_Y = 58;
	private static final double LEAN = 8; // shoulders sit this far in front of the hips
	private static final double TORSO = 26;
	private static final double HEAD_RADIUS = 10;
	private static final double THIGH = 18;
	private static final double SHIN = 18;
	private static final double UPPER_ARM = 14;
	private static final double FOREARM = 13;

	private final Timer timer = new Timer(FRAME_MS, e -> step());
	private double phase;
	private int targetX;
	private int frames;

	StickmanRunner() {
		setOpaque(false);
		setSize(SIZE, SIZE);
	}

	/** Puts the runner at a spot straight away, without running there. */
	void placeAt(int x, int y) {
		setBounds(x, y, SIZE, SIZE);
		targetX = x;
	}

	/** Runs to a new x position over the next few frames. */
	void moveTo(int x) {
		targetX = x;
	}

	/** Stops the animation for good; called when the level ends or closes. */
	void stop() {
		timer.stop();
	}

	@Override
	public void addNotify() {
		super.addNotify();
		timer.start();
	}

	@Override
	public void removeNotify() {
		timer.stop();
		super.removeNotify();
	}

	private void step() {
		frames++;
		int x = getX();
		int distance = targetX - x;
		phase += distance == 0 ? STRIDE : STRIDE * 2;
		if (distance != 0) {
			// Cover a quarter of the remaining gap each frame (at least MIN_GLIDE px) so fast typists
			// never leave the runner far behind.
			int glide = Math.max(MIN_GLIDE, Math.abs(distance) / 4);
			setLocation(x + (int) Math.signum(distance) * Math.min(glide, Math.abs(distance)), getY());
		}
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			// A light outline first, then the black figure on top, so it shows on dark and light backgrounds.
			g2.setColor(OUTLINE_COLOR);
			g2.setStroke(OUTLINE);
			drawFigure(g2);
			g2.setColor(LINE_COLOR);
			g2.setStroke(LINE);
			drawFigure(g2);
		} finally {
			g2.dispose();
		}
	}

	/**
	 * One frame of the run cycle. Angles are measured from straight down; positive means forward.
	 * Legs swing opposite each other, each arm swings opposite its leg, and the body bobs up and
	 * down twice per cycle.
	 */
	private void drawFigure(Graphics2D g2) {
		double swing = Math.sin(phase);
		double bob = Math.abs(Math.sin(phase)) * 4; // highest mid-stride, when both feet are off the ground
		Point2D hip = new Point2D.Double(HIP_X, HIP_Y - bob);
		Point2D neck = new Point2D.Double(HIP_X + LEAN, hip.getY() - TORSO);
		Point2D shoulder = between(neck, hip, 0.2);

		for (int side = -1; side <= 1; side += 2) {
			double thigh = side * swing * 0.8;
			// The knee bends most while the leg swings forward, lifting the foot behind the body.
			double bend = 0.25 + 1.1 * Math.max(0, side * Math.cos(phase));
			Point2D knee = limb(hip, thigh, THIGH);
			line(g2, hip, knee);
			line(g2, knee, limb(knee, thigh - bend, SHIN));

			double upperArm = -side * swing * 0.9;
			Point2D elbow = limb(shoulder, upperArm, UPPER_ARM);
			line(g2, shoulder, elbow);
			line(g2, elbow, limb(elbow, upperArm + 1.5, FOREARM));
		}
		line(g2, hip, neck);
		g2.draw(new Ellipse2D.Double(neck.getX() + 3 - HEAD_RADIUS, neck.getY() - 2 * HEAD_RADIUS - 1,
				2 * HEAD_RADIUS, 2 * HEAD_RADIUS));
	}

	private static Point2D limb(Point2D from, double angle, double length) {
		return new Point2D.Double(from.getX() + Math.sin(angle) * length, from.getY() + Math.cos(angle) * length);
	}

	private static Point2D between(Point2D a, Point2D b, double t) {
		return new Point2D.Double(a.getX() + (b.getX() - a.getX()) * t, a.getY() + (b.getY() - a.getY()) * t);
	}

	private static void line(Graphics2D g2, Point2D a, Point2D b) {
		g2.draw(new Line2D.Double(a, b));
	}

	// Read by the automated tests.
	int targetX() {
		return targetX;
	}

	boolean isAnimating() {
		return timer.isRunning();
	}

	int framesDrawn() {
		return frames;
	}
}
