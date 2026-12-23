import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The stick figure, drawn in code. One call draws one frame; screens animate it by moving the
 * phase (the run cycle) and the pose time on. Besides running it can stumble, cheer, catch its
 * breath and sit down defeated, and it wears whatever Outfit you picked in the wardrobe.
 */
final class Stickman {
	enum Pose {
		/** The run cycle (also jogging on the spot). */
		RUN,
		/** Arms flung up after a wrong key. */
		STUMBLE,
		/** Arms up, waving: level complete. */
		CHEER,
		/** Bent over, hands on knees: time up or caught. */
		TIRED,
		/** Sitting on the ground: out of lives. */
		SLUMP
	}

	private static final Stroke LINE = new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke OUTLINE = new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke THIN = new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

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

	private static final Color RED = new Color(210, 40, 55);
	private static final Color GOLD = new Color(245, 190, 30);
	private static final Color GOLD_EDGE = new Color(150, 100, 0);

	/** Where every joint is in one frame. Index 0 is the far limb, 1 the near one. */
	private static final class Body {
		Point2D hip;
		Point2D neck;
		Point2D shoulder;
		Point2D head;
		double headTilt;
		final Point2D[] knee = new Point2D[2];
		final Point2D[] foot = new Point2D[2];
		final Point2D[] elbow = new Point2D[2];
		final Point2D[] hand = new Point2D[2];
	}

	private Stickman() {
	}

	/** A plain runner. */
	static void draw(Graphics2D g, double x, double footY, double scale, double phase, double lift, double tilt,
			boolean onDark) {
		draw(g, x, footY, scale, phase, lift, tilt, onDark, Pose.RUN, 0, Outfit.PLAIN);
	}

	/**
	 * Draws the figure standing on footY.
	 *
	 * @param scale    1 is about 100 pixels tall
	 * @param phase    position in the run cycle (radians); add about 15 per second for a sprint
	 * @param lift     how far above the ground (for jumps)
	 * @param tilt     lean in radians, positive leans forward
	 * @param onDark   draw a white figure for dark backgrounds (unless the outfit has a colour)
	 * @param poseTime seconds since the pose started; drives waving, flailing and breathing
	 */
	static void draw(Graphics2D g, double x, double footY, double scale, double phase, double lift, double tilt,
			boolean onDark, Pose pose, double poseTime, Outfit outfit) {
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
			Body body = body(pose, phase, poseTime);
			boolean moving = pose == Pose.RUN || pose == Pose.STUMBLE || pose == Pose.CHEER;
			back(g2, body, outfit, phase, poseTime, moving);
			Color colour = outfit.colour();
			g2.setColor(onDark ? new Color(0, 0, 0, 150) : new Color(255, 255, 255, 210));
			g2.setStroke(OUTLINE);
			figure(g2, body);
			g2.setColor(colour != null ? colour : onDark ? new Color(248, 248, 252) : Color.BLACK);
			g2.setStroke(LINE);
			figure(g2, body);
			neck(g2, body, outfit, phase);
			hat(g2, body, outfit, phase);
		} finally {
			g2.dispose();
		}
	}

	// ---- Poses ---------------------------------------------------------------------------------

	/** Angles are measured from straight down; positive means forward. */
	private static Body body(Pose pose, double phase, double t) {
		Body b = new Body();
		switch (pose) {
		case CHEER:
			b.hip = p(HIP_X, HIP_Y);
			b.neck = p(HIP_X + 2, HIP_Y - TORSO);
			b.shoulder = between(b.neck, b.hip, 0.15);
			for (int i = 0; i < 2; i++) {
				int side = i * 2 - 1;
				b.knee[i] = limb(b.hip, side * 0.18, THIGH);
				b.foot[i] = limb(b.knee[i], side * 0.1, SHIN);
				double upper = Math.PI - side * 1.0 + Math.sin(t * 11 + i * 1.3) * 0.2;
				b.elbow[i] = limb(b.shoulder, upper, UPPER_ARM);
				b.hand[i] = limb(b.elbow[i], upper + side * 0.5, FOREARM);
			}
			b.head = p(b.neck.getX() + 1, b.neck.getY() - HEAD_RADIUS - 1);
			break;
		case TIRED: {
			double breath = Math.sin(t * 5);
			b.hip = p(HIP_X - 4, 59 + breath * 0.3);
			b.neck = p(b.hip.getX() + 22, b.hip.getY() - 14 + breath);
			b.shoulder = between(b.neck, b.hip, 0.15);
			for (int i = 0; i < 2; i++) {
				int side = i * 2 - 1;
				b.knee[i] = limb(b.hip, 0.15 + side * 0.12, THIGH);
				b.foot[i] = limb(b.knee[i], -0.05 + side * 0.08, SHIN);
			}
			for (int i = 0; i < 2; i++) {
				b.hand[i] = p(b.knee[1].getX() + 2 + i * 2, b.knee[1].getY() - 3);
				b.elbow[i] = p((b.shoulder.getX() + b.hand[i].getX()) / 2 + 3, (b.shoulder.getY() + b.hand[i].getY()) / 2 + 2);
			}
			b.head = p(b.neck.getX() + 9, b.neck.getY() - 5);
			b.headTilt = 0.6;
			break;
		}
		case SLUMP: {
			double sigh = Math.sin(t * 2) * 0.8;
			b.hip = p(HIP_X - 6, 88);
			b.neck = p(b.hip.getX() + 10, b.hip.getY() - 24 + sigh);
			b.shoulder = between(b.neck, b.hip, 0.15);
			for (int i = 0; i < 2; i++) {
				int side = i * 2 - 1;
				b.knee[i] = p(b.hip.getX() + 15 + side, 78 + i * 2);
				b.foot[i] = p(b.hip.getX() + 32 + side * 2, 93);
				b.elbow[i] = p(b.shoulder.getX() + 3 + side * 2, b.shoulder.getY() + 13);
				b.hand[i] = p(b.elbow[i].getX() + 4, 91);
			}
			b.head = p(b.neck.getX() + 8, b.neck.getY() - 6);
			b.headTilt = 0.7;
			break;
		}
		default: { // RUN and STUMBLE share the legs
			double swing = Math.sin(phase);
			double bob = Math.abs(Math.sin(phase)) * 4;
			b.hip = p(HIP_X, HIP_Y - bob);
			b.neck = p(HIP_X + LEAN, b.hip.getY() - TORSO);
			b.shoulder = between(b.neck, b.hip, 0.2);
			for (int i = 0; i < 2; i++) {
				int side = i * 2 - 1;
				double thigh = side * swing * 0.8;
				// The knee bends most while the leg swings forward, lifting the foot behind the body.
				double bend = 0.25 + 1.1 * Math.max(0, side * Math.cos(phase));
				b.knee[i] = limb(b.hip, thigh, THIGH);
				b.foot[i] = limb(b.knee[i], thigh - bend, SHIN);
				double upper;
				double forearm;
				if (pose == Pose.STUMBLE) {
					// Arms thrown up to catch the balance.
					upper = Math.PI * 0.75 + side * 0.5 + Math.sin(t * 30 + i * 2) * 0.5;
					forearm = upper + 0.4 * Math.sin(t * 24 + i);
				} else {
					upper = -side * swing * 0.9;
					forearm = upper + 1.5;
				}
				b.elbow[i] = limb(b.shoulder, upper, UPPER_ARM);
				b.hand[i] = limb(b.elbow[i], forearm, FOREARM);
			}
			b.head = p(b.neck.getX() + 3, b.neck.getY() - HEAD_RADIUS - 1);
			break;
		}
		}
		return b;
	}

	private static void figure(Graphics2D g2, Body b) {
		for (int i = 0; i < 2; i++) {
			line(g2, b.hip, b.knee[i]);
			line(g2, b.knee[i], b.foot[i]);
			line(g2, b.shoulder, b.elbow[i]);
			line(g2, b.elbow[i], b.hand[i]);
		}
		line(g2, b.hip, b.neck);
		g2.draw(new Ellipse2D.Double(b.head.getX() - HEAD_RADIUS, b.head.getY() - HEAD_RADIUS, 2 * HEAD_RADIUS,
				2 * HEAD_RADIUS));
	}

	// ---- Outfit --------------------------------------------------------------------------------

	/**
	 * A drawing space that follows the body: the origin halfway up the back, x pointing the way the
	 * runner faces and y running down the back from neck to hip. Returns the torso length.
	 */
	private static double torso(Graphics2D g, Body b) {
		double dx = b.neck.getX() - b.hip.getX();
		double dy = b.neck.getY() - b.hip.getY();
		Point2D middle = between(b.neck, b.hip, 0.5);
		g.translate(middle.getX(), middle.getY());
		g.rotate(Math.atan2(dy, dx) + Math.PI / 2);
		return Math.sqrt(dx * dx + dy * dy);
	}

	private static void back(Graphics2D g2, Body b, Outfit outfit, double phase, double t, boolean moving) {
		int item = outfit.get(Outfit.Slot.BACK);
		if (item == 0) {
			return;
		}
		Graphics2D g = (Graphics2D) g2.create();
		try {
			double half = torso(g, b) / 2;
			switch (item) {
			case 1: // backpack
				g.setColor(new Color(230, 120, 40));
				g.fill(new RoundRectangle2D.Double(-15, -half + 4, 12, 18, 5, 5));
				g.setColor(new Color(150, 70, 20));
				g.setStroke(THIN);
				g.draw(new RoundRectangle2D.Double(-15, -half + 4, 12, 18, 5, 5));
				g.draw(new Line2D.Double(-14, -half + 12, -4, -half + 12));
				break;
			case 2: { // cape
				double flap = moving ? Math.sin(phase * 1.3) : Math.sin(t * 2) * 0.3;
				double tailX = -24 + 5 * flap;
				double tailY = half + 4 + 4 * Math.sin(phase);
				Path2D cape = new Path2D.Double();
				cape.moveTo(0, -half + 1);
				cape.quadTo(-12, -2, tailX, tailY);
				cape.lineTo(tailX + 11, tailY + 6);
				cape.quadTo(-4, 4, -2, -half + 4);
				cape.closePath();
				g.setColor(RED);
				g.fill(cape);
				g.setColor(new Color(120, 10, 25));
				g.setStroke(THIN);
				g.draw(cape);
				break;
			}
			case 3: { // jetpack
				g.setColor(new Color(150, 156, 170));
				g.fill(new RoundRectangle2D.Double(-15, -half + 3, 11, 19, 4, 4));
				g.setColor(new Color(70, 74, 86));
				g.setStroke(THIN);
				g.draw(new RoundRectangle2D.Double(-15, -half + 3, 11, 19, 4, 4));
				if (moving) {
					double flame = 9 + 6 * Math.abs(Math.sin(phase * 3.1)) + 3 * Math.abs(Math.sin(t * 37));
					Path2D fire = new Path2D.Double();
					fire.moveTo(-14, -half + 22);
					fire.lineTo(-5, -half + 22);
					fire.lineTo(-9.5, -half + 22 + flame);
					fire.closePath();
					g.setColor(new Color(255, 140, 20));
					g.fill(fire);
					Path2D core = new Path2D.Double();
					core.moveTo(-12, -half + 22);
					core.lineTo(-7, -half + 22);
					core.lineTo(-9.5, -half + 22 + flame * 0.55);
					core.closePath();
					g.setColor(new Color(255, 236, 120));
					g.fill(core);
				}
				break;
			}
			default: { // wings
				double flap = moving ? Math.sin(phase * 0.5) * 0.35 : 0.1;
				for (int k = 0; k < 2; k++) {
					Graphics2D wing = (Graphics2D) g.create();
					wing.translate(-2 - k * 3, -half + 5);
					wing.rotate(-0.5 - flap - k * 0.25);
					Path2D shape = new Path2D.Double();
					shape.moveTo(0, 0);
					shape.quadTo(-10, -22, -30, -16);
					shape.quadTo(-22, -8, -26, -2);
					shape.quadTo(-14, 2, 0, 0);
					shape.closePath();
					wing.setColor(new Color(255, 255, 255, k == 0 ? 200 : 245));
					wing.fill(shape);
					wing.setColor(new Color(150, 170, 200));
					wing.setStroke(THIN);
					wing.draw(shape);
					wing.dispose();
				}
				break;
			}
			}
		} finally {
			g.dispose();
		}
	}

	private static void neck(Graphics2D g2, Body b, Outfit outfit, double phase) {
		int item = outfit.get(Outfit.Slot.NECK);
		if (item == 0) {
			return;
		}
		Graphics2D g = (Graphics2D) g2.create();
		try {
			double top = -torso(g, b) / 2;
			switch (item) {
			case 1: { // scarf
				g.setColor(RED);
				g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(new Line2D.Double(-3, top + 3, 4, top + 3));
				Path2D tail = new Path2D.Double();
				tail.moveTo(-3, top + 3);
				tail.lineTo(-12, top + 5 + 2 * Math.sin(phase));
				tail.lineTo(-20, top + 3 + 4 * Math.sin(phase + 1.2));
				g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(tail);
				break;
			}
			case 2: { // bow tie
				double y = top + 4;
				Path2D bow = new Path2D.Double();
				bow.moveTo(2, y);
				bow.lineTo(-3, y - 4);
				bow.lineTo(-3, y + 4);
				bow.closePath();
				bow.moveTo(2, y);
				bow.lineTo(7, y - 4);
				bow.lineTo(7, y + 4);
				bow.closePath();
				g.setColor(RED);
				g.fill(bow);
				g.setColor(new Color(120, 10, 25));
				g.setStroke(THIN);
				g.draw(bow);
				break;
			}
			default: { // medal
				g.setColor(new Color(40, 110, 220));
				g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(new Line2D.Double(-2, top + 1, 4, top + 11));
				g.draw(new Line2D.Double(3, top + 1, 4, top + 11));
				g.setColor(GOLD);
				g.fill(new Ellipse2D.Double(0, top + 10, 8, 8));
				g.setColor(GOLD_EDGE);
				g.setStroke(THIN);
				g.draw(new Ellipse2D.Double(0, top + 10, 8, 8));
				break;
			}
			}
		} finally {
			g.dispose();
		}
	}

	private static void hat(Graphics2D g2, Body b, Outfit outfit, double phase) {
		int item = outfit.get(Outfit.Slot.HAT);
		if (item == 0) {
			return;
		}
		Graphics2D g = (Graphics2D) g2.create();
		try {
			g.translate(b.head.getX(), b.head.getY());
			g.rotate(b.headTilt);
			double r = HEAD_RADIUS;
			g.setStroke(THIN);
			switch (item) {
			case 1: // cap
				g.setColor(RED);
				g.fill(new Arc2D.Double(-r - 1, -r - 1, 2 * r + 2, 2 * r + 2, 0, 180, Arc2D.CHORD));
				g.fill(new RoundRectangle2D.Double(2, -3, 16, 4, 3, 3));
				g.setColor(new Color(120, 10, 25));
				g.draw(new Arc2D.Double(-r - 1, -r - 1, 2 * r + 2, 2 * r + 2, 0, 180, Arc2D.CHORD));
				break;
			case 2: { // headband with flying ties
				g.setColor(RED);
				g.fill(new Rectangle2D.Double(-r - 0.5, -6, 2 * r + 1, 4.5));
				Path2D ties = new Path2D.Double();
				ties.moveTo(-r, -4);
				ties.lineTo(-r - 9, -2 + 2 * Math.sin(phase * 1.5));
				ties.moveTo(-r, -3);
				ties.lineTo(-r - 7, 2 + 2 * Math.sin(phase * 1.5 + 1));
				g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(ties);
				break;
			}
			case 3: { // party hat
				Path2D cone = new Path2D.Double();
				cone.moveTo(-7, -r + 2);
				cone.lineTo(7, -r + 2);
				cone.lineTo(1, -r - 17);
				cone.closePath();
				g.setColor(new Color(255, 90, 160));
				g.fill(cone);
				g.setColor(new Color(255, 230, 80));
				g.setStroke(new BasicStroke(2f));
				g.draw(new Line2D.Double(-4.5, -r - 3, 5.5, -r - 3));
				g.draw(new Line2D.Double(-2, -r - 9, 3.5, -r - 9));
				g.fill(new Ellipse2D.Double(-2, -r - 20, 6, 6));
				break;
			}
			case 4: // top hat
				g.setColor(new Color(30, 30, 38));
				g.fill(new Rectangle2D.Double(-7, -r - 15, 14, 16));
				g.fill(new RoundRectangle2D.Double(-11, -r - 1, 22, 3.5, 2, 2));
				g.setColor(RED);
				g.fill(new Rectangle2D.Double(-7, -r - 4, 14, 3));
				g.setColor(new Color(255, 255, 255, 120));
				g.draw(new Rectangle2D.Double(-7, -r - 15, 14, 16));
				break;
			case 5: { // wizard hat
				Path2D cone = new Path2D.Double();
				cone.moveTo(-10, -r + 1);
				cone.lineTo(10, -r + 1);
				cone.quadTo(2, -r - 12, -7, -r - 25);
				cone.closePath();
				g.setColor(new Color(60, 70, 190));
				g.fill(cone);
				g.fill(new Ellipse2D.Double(-13, -r - 1, 26, 5));
				g.setColor(new Color(255, 230, 80));
				g.fill(new Ellipse2D.Double(-1, -r - 10, 5, 5));
				break;
			}
			default: { // crown
				Path2D crown = new Path2D.Double();
				crown.moveTo(-8, -r + 2);
				crown.lineTo(-8, -r - 8);
				crown.lineTo(-4, -r - 3);
				crown.lineTo(0, -r - 11);
				crown.lineTo(4, -r - 3);
				crown.lineTo(8, -r - 8);
				crown.lineTo(8, -r + 2);
				crown.closePath();
				g.setColor(GOLD);
				g.fill(crown);
				g.setColor(GOLD_EDGE);
				g.draw(crown);
				g.setColor(RED);
				g.fill(new Ellipse2D.Double(-1.5, -r - 3, 3, 3));
				break;
			}
			}
		} finally {
			g.dispose();
		}
	}

	// ---- Geometry ------------------------------------------------------------------------------

	private static Point2D p(double x, double y) {
		return new Point2D.Double(x, y);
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
