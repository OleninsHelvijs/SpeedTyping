/**
 * Short sound effects, made in code like the background sound: a tick for each right key, a thud
 * for a mistake, jingles for finishing a level and so on. render returns the samples (-1 to 1);
 * Sound mixes them over the background.
 */
enum Sfx {
	/** A right key. The pitch rises a little with the streak. */
	TICK,
	/** A wrong key. */
	MISS,
	/** A star appearing on the results. */
	STAR,
	/** Every 10 keys in a row. */
	STREAK,
	/** Level complete. */
	LEVEL_DONE,
	/** A new world unlocked, a chaser beaten or a trophy won. */
	FANFARE,
	/** Time up or caught. */
	FAIL,
	/** Out of lives. */
	GAME_OVER,
	/** Moving between buttons. */
	MOVE,
	/** Pressing a button. */
	SELECT,
	/** Trying a locked level or item. */
	LOCKED,
	/** The chaser is close. */
	HEARTBEAT;

	private static final int RATE = Ambience.SAMPLE_RATE;
	private static final double C5 = 523.25;

	/** Makes the effect. pitch 1 is normal; 2 is an octave higher. */
	float[] render(double pitch) {
		switch (this) {
		case TICK:
			return tone(new double[] { 1500 * pitch }, 0.045, 0.002, 70, 0.22, 0.15);
		case MISS:
			return thud();
		case STAR:
			return tone(new double[] { 1318.5 * pitch, 1975.5 * pitch }, 0.45, 0.004, 7, 0.22, 0);
		case STREAK:
			return sweep(600, 1600, 0.22, 0.2);
		case LEVEL_DONE:
			return melody(new double[] { 1, 1.26, 1.5, 2 }, 0.09, 0.5, 0.2);
		case FANFARE:
			return melody(new double[] { 1, 1.26, 1.5, 2, 1.5, 2 }, 0.11, 0.9, 0.22);
		case FAIL:
			return melody(new double[] { 0.75, 0.63 }, 0.16, 0.4, 0.18);
		case GAME_OVER:
			return melody(new double[] { 0.75, 0.63, 0.5, 0.375 }, 0.2, 0.7, 0.2);
		case MOVE:
			return tone(new double[] { 900 }, 0.03, 0.002, 90, 0.08, 0);
		case SELECT:
			return melody(new double[] { 1.5, 2 }, 0.05, 0.12, 0.12);
		case LOCKED:
			return tone(new double[] { 140, 147 }, 0.18, 0.005, 14, 0.2, 0.05);
		default:
			return heartbeat();
		}
	}

	/** Notes that ring out together: sine waves with a quick attack and an exponential fade, plus a bit of noise. */
	private static float[] tone(double[] freqs, double seconds, double attack, double decay, double volume, double noise) {
		int n = (int) (seconds * RATE);
		float[] out = new float[n];
		long seed = 12345;
		for (int i = 0; i < n; i++) {
			double t = (double) i / RATE;
			double env = Math.min(1, t / attack) * Math.exp(-t * decay);
			double sum = 0;
			for (double f : freqs) {
				sum += Math.sin(2 * Math.PI * f * t);
			}
			seed ^= seed << 13;
			seed ^= seed >>> 7;
			seed ^= seed << 17;
			double white = ((seed >>> 11) * 0x1.0p-53) * 2 - 1;
			out[i] = (float) ((sum / freqs.length + white * noise) * env * volume);
		}
		return fadeOut(out);
	}

	/** A short low drum hit that slides down in pitch. */
	private static float[] thud() {
		int n = (int) (0.2 * RATE);
		float[] out = new float[n];
		double phase = 0;
		for (int i = 0; i < n; i++) {
			double t = (double) i / RATE;
			double f = 70 + 130 * Math.exp(-t * 25);
			phase += 2 * Math.PI * f / RATE;
			double square = Math.signum(Math.sin(phase * 3)) * 0.15;
			out[i] = (float) ((Math.sin(phase) + square) * Math.exp(-t * 16) * Math.min(1, t / 0.003) * 0.4);
		}
		return fadeOut(out);
	}

	/** A quick rising whistle. */
	private static float[] sweep(double from, double to, double seconds, double volume) {
		int n = (int) (seconds * RATE);
		float[] out = new float[n];
		double phase = 0;
		for (int i = 0; i < n; i++) {
			double t = (double) i / n;
			phase += 2 * Math.PI * (from + (to - from) * t * t) / RATE;
			out[i] = (float) (Math.sin(phase) * Math.sin(Math.PI * t) * volume);
		}
		return out;
	}

	/** Notes one after another (ratios of C5), each a soft bell; the last one rings longer. */
	private static float[] melody(double[] ratios, double step, double tail, double volume) {
		int n = (int) ((step * ratios.length + tail) * RATE);
		float[] out = new float[n];
		for (int k = 0; k < ratios.length; k++) {
			int start = (int) (k * step * RATE);
			double f = C5 * ratios[k];
			double ring = k == ratios.length - 1 ? 4 : 9;
			for (int i = start; i < n; i++) {
				double t = (double) (i - start) / RATE;
				double env = Math.min(1, t / 0.006) * Math.exp(-t * ring);
				// A triangle-ish tone: the main note plus a quieter octave and fifth above.
				double s = Math.sin(2 * Math.PI * f * t) + 0.3 * Math.sin(4 * Math.PI * f * t) + 0.12 * Math.sin(6 * Math.PI * f * t);
				out[i] += (float) (s * env * volume / 1.42);
			}
		}
		return fadeOut(out);
	}

	/** Two low thumps, like a heartbeat. */
	private static float[] heartbeat() {
		int n = (int) (0.45 * RATE);
		float[] out = new float[n];
		for (int beat = 0; beat < 2; beat++) {
			int start = (int) (beat * 0.17 * RATE);
			for (int i = start; i < n; i++) {
				double t = (double) (i - start) / RATE;
				out[i] += (float) (Math.sin(2 * Math.PI * 55 * t) * Math.exp(-t * 18) * Math.min(1, t / 0.004)
						* (beat == 0 ? 0.45 : 0.32));
			}
		}
		return fadeOut(out);
	}

	/** The last 5 ms fade to zero so nothing clicks. */
	private static float[] fadeOut(float[] out) {
		int fade = Math.min(out.length, RATE / 200);
		for (int i = 0; i < fade; i++) {
			out[out.length - 1 - i] *= (float) i / fade;
		}
		return out;
	}
}
