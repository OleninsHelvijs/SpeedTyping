import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;

/**
 * The running stick figure, drawn in code. One call draws one frame of the run cycle; screens
 * animate it by increasing the phase over time.
 */
final class Stickman {
	private static final Stroke LINE = new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke OUTLINE = new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	// Body measurements for a figure facing right, about 100 units tall, feet at FOOT_Y.
	private static final double HIP_X = 46;
	private static final double HIP_Y = 58;
	private static final double FOOT_Y = 94;
	private static final double LEAN = 8; // shoulders sit this far in front of the hips
	private static final double TORSO = 26;
	private static final double HEAD_RADIUS = 10;
	private static final double THIGH = 18;
	private static final double SHIN = 18;
	private static final double UPPER_ARM = 14;
	private static final double FOREARM = 13;

	private Stickman() {
	}

	/**
	 * Draws the runner standing on footY.
	 *
	 * @param scale 1 is about 100 pixels tall
	 * @param phase position in the run cycle (radians); add about 15 per second for a sprint
	 * @param lift  how far above the ground (for jumps)
	 * @param tilt  lean in radians; about 1.5 lies flat on the face (used when the runner trips)
	 * @param onDark draw a white figure for dark backgrounds
	 */
	static void draw(Graphics2D g, double x, double footY, double scale, double phase, double lift, double tilt,
			boolean onDark) {
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			double shadow = 46 * scale * Math.max(0.4, 1 - lift / 80);
			g2.setColor(new Color(0, 0, 0, 55));
			g2.fill(new Ellipse2D.Double(x - shadow / 2, footY - 4 * scale, shadow, 9 * scale));

			g2.translate(x, footY - lift);
			g2.rotate(tilt);
			g2.scale(scale, scale);
			g2.translate(-HIP_X, -FOOT_Y);
			g2.setColor(onDark ? new Color(0, 0, 0, 150) : new Color(255, 255, 255, 210));
			g2.setStroke(OUTLINE);
			figure(g2, phase);
			g2.setColor(onDark ? new Color(248, 248, 252) : Color.BLACK);
			g2.setStroke(LINE);
			figure(g2, phase);
		} finally {
			g2.dispose();
		}
	}

	/**
	 * One frame of the run cycle. Angles are measured from straight down; positive means forward.
	 * Legs swing opposite each other, each arm swings opposite its leg, and the body bobs up mid-stride.
	 */
	private static void figure(Graphics2D g2, double phase) {
		double swing = Math.sin(phase);
		double bob = Math.abs(Math.sin(phase)) * 4;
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
}
