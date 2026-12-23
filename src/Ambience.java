import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A world's background sound, made from scratch while it plays (no sound files): wind, waves,
 * birds, crickets, traffic, chimes and soft chords, mixed differently for each Theme.
 *
 * render fills a buffer with the next samples (-1 to 1). It is plain maths with no sound card,
 * so it can be tested anywhere; Sound sends the samples to the speakers.
 */
final class Ambience {
	static final int SAMPLE_RATE = 22050;

	/** How loud each ingredient is for this theme (0 = not used). */
	private final double wind;
	/** 0 = deep rumble, 1 = airy hiss. */
	private final double windTone;
	/** 0 = steady, 1 = strong gusts. */
	private final double gusts;
	private final double waves;
	private final double birds;
	private final double crickets;
	private final double traffic;
	private final double chimes;
	private final double pad;
	/** Chord for the pad, in Hz. */
	private final double[] chord;

	private long seed;
	private long sample;
	private double windLow;
	private double windHigh;
	private double waveLow;
	private double humLow;
	private double nextBird;
	private double nextCar;
	private double nextChime;
	private final double[] padPhase;
	private final List<Voice> voices = new ArrayList<>();

	/** A short sound playing on top of the background: one bird chirp, a passing car or a chime. */
	private abstract static class Voice {
		double delay;
		double age;
		final double length;

		Voice(double delay, double length) {
			this.delay = delay;
			this.length = length;
		}

		/** Next sample; age runs from 0 to length seconds. */
		abstract double next(Ambience a);
	}

	/** A quick whistle that glides in pitch, like a small bird. */
	private static final class Chirp extends Voice {
		private final double from;
		private final double to;
		private final double volume;
		private double phase;

		Chirp(double delay, double length, double from, double to, double volume) {
			super(delay, length);
			this.from = from;
			this.to = to;
			this.volume = volume;
		}

		@Override
		double next(Ambience a) {
			double t = age / length;
			double freq = from + (to - from) * t + Math.sin(age * 2 * Math.PI * 38) * 120;
			phase += 2 * Math.PI * freq / SAMPLE_RATE;
			return Math.sin(phase) * Math.sin(Math.PI * t) * volume;
		}
	}

	/** A car driving past in the distance: a low rumble that swells and fades. */
	private static final class Car extends Voice {
		private final double volume;
		private double low;

		Car(double length, double volume) {
			super(0, length);
			this.volume = volume;
		}

		@Override
		double next(Ambience a) {
			low += (a.noise() - low) * 0.03;
			double t = age / length;
			double swell = Math.pow(Math.sin(Math.PI * t), 3);
			return low * swell * volume * 3;
		}
	}

	/** A soft bell that rings out. */
	private static final class Chime extends Voice {
		private final double freq;
		private final double volume;
		private double phase;

		Chime(double freq, double volume) {
			super(0, 4);
			this.freq = freq;
			this.volume = volume;
		}

		@Override
		double next(Ambience a) {
			phase += 2 * Math.PI * freq / SAMPLE_RATE;
			double attack = Math.min(1, age / 0.01);
			return (Math.sin(phase) + 0.3 * Math.sin(phase * 2.76)) * Math.exp(-age * 1.4) * attack * volume;
		}
	}

	Ambience(Theme theme, long seed) {
		this.seed = seed ^ 0x9E3779B97F4A7C15L;
		double[] none = {};
		switch (theme) {
		case MEADOW:
			wind = 0.25; windTone = 0.5; gusts = 0.4; waves = 0; birds = 0.8; crickets = 0; traffic = 0; chimes = 0; pad = 0;
			chord = none;
			break;
		case BEACH:
			wind = 0.15; windTone = 0.6; gusts = 0.3; waves = 0.9; birds = 0.15; crickets = 0; traffic = 0; chimes = 0; pad = 0;
			chord = none;
			break;
		case FOREST:
			wind = 0.3; windTone = 0.75; gusts = 0.6; waves = 0; birds = 1.0; crickets = 0; traffic = 0; chimes = 0; pad = 0;
			chord = none;
			break;
		case DESERT:
			wind = 0.65; windTone = 0.3; gusts = 1.0; waves = 0; birds = 0; crickets = 0; traffic = 0; chimes = 0; pad = 0.12;
			chord = new double[] { 73.4, 110, 146.8 };
			break;
		case SNOW:
			wind = 0.4; windTone = 0.85; gusts = 0.5; waves = 0; birds = 0; crickets = 0; traffic = 0; chimes = 0.5; pad = 0;
			chord = none;
			break;
		case SUNSET:
			wind = 0.15; windTone = 0.5; gusts = 0.3; waves = 0; birds = 0.25; crickets = 0.2; traffic = 0; chimes = 0; pad = 0.35;
			chord = new double[] { 130.8, 196, 246.9, 329.6 };
			break;
		case CITY:
			wind = 0.1; windTone = 0.4; gusts = 0.2; waves = 0; birds = 0; crickets = 0; traffic = 0.8; chimes = 0; pad = 0.12;
			chord = new double[] { 98, 146.8, 233.1 };
			break;
		case MOUNTAINS:
			wind = 0.55; windTone = 0.45; gusts = 0.8; waves = 0; birds = 0.3; crickets = 0; traffic = 0; chimes = 0; pad = 0;
			chord = none;
			break;
		case NIGHT:
			wind = 0.15; windTone = 0.5; gusts = 0.3; waves = 0; birds = 0; crickets = 0.9; traffic = 0; chimes = 0; pad = 0.15;
			chord = new double[] { 110, 164.8, 220 };
			break;
		default: // SPACE
			wind = 0; windTone = 0; gusts = 0; waves = 0; birds = 0; crickets = 0; traffic = 0; chimes = 0.25; pad = 0.6;
			chord = new double[] { 55, 82.4, 110.1, 164.6, 220.4 };
			break;
		}
		padPhase = new double[chord.length];
		nextBird = 1 + random() * 3;
		nextCar = random() * 4;
		nextChime = 2 + random() * 4;
	}

	/** Fills out[0..count) with the next samples, each between -1 and 1. */
	void render(float[] out, int count) {
		for (int i = 0; i < count; i++) {
			out[i] = (float) Math.tanh(nextSample());
		}
	}

	private double nextSample() {
		double t = (double) sample++ / SAMPLE_RATE;
		double dt = 1.0 / SAMPLE_RATE;
		double out = 0;

		if (wind > 0) {
			// Wind: noise through two soft filters; the gust curve moves both its loudness and its brightness.
			double gust = 1 - gusts * (0.5 + 0.5 * Math.sin(t * 0.37 + Math.sin(t * 0.13) * 2.5));
			double white = noise();
			windLow += (white - windLow) * (0.004 + 0.02 * gust);
			windHigh += (white - windHigh) * (0.08 + 0.2 * windTone);
			double hiss = (windHigh - windLow) * windTone * 0.25;
			out += (windLow * 7 * (1 - windTone * 0.5) + hiss) * gust * wind;
		}
		if (waves > 0) {
			// A wave rolls in every 8 seconds or so: the noise gets louder and brighter, then pulls back.
			double swell = Math.pow(0.5 + 0.5 * Math.sin(2 * Math.PI * t / 8.3 + Math.sin(t * 0.21)), 2.5);
			waveLow += (noise() - waveLow) * (0.02 + 0.12 * swell);
			out += waveLow * (0.15 + 1.4 * swell) * waves;
		}
		if (crickets > 0) {
			// Two crickets chirping in short bursts at slightly different speeds.
			for (int k = 0; k < 2; k++) {
				double rate = k == 0 ? 1.1 : 0.83;
				double burst = (t * rate + k * 0.37) % 1.0;
				if (burst < 0.28) {
					double pulse = Math.max(0, Math.sin(2 * Math.PI * (k == 0 ? 32 : 27) * t));
					out += Math.sin(2 * Math.PI * (k == 0 ? 4300 : 3900) * t) * pulse * 0.05 * crickets;
				}
			}
		}
		if (traffic > 0) {
			humLow += (noise() - humLow) * 0.006;
			out += humLow * 2.5 * traffic;
			nextCar -= dt;
			if (nextCar <= 0) {
				nextCar = 2.5 + random() * 5;
				voices.add(new Car(3 + random() * 3, 0.5 * traffic));
			}
		}
		if (birds > 0) {
			nextBird -= dt;
			if (nextBird <= 0) {
				nextBird = (1.5 + random() * 5) / birds;
				addBirdCall();
			}
		}
		if (chimes > 0) {
			nextChime -= dt;
			if (nextChime <= 0) {
				nextChime = 3 + random() * 6;
				double[] notes = { 784, 880, 1047, 1175, 1319, 1568 }; // a pentatonic scale, so any two notes sound fine together
				voices.add(new Chime(notes[(int) (random() * notes.length)], 0.12 * chimes));
			}
		}
		if (pad > 0) {
			// A slow, soft chord: every note fades in and out on its own, so it never sounds like a loop.
			double sum = 0;
			for (int k = 0; k < chord.length; k++) {
				padPhase[k] += 2 * Math.PI * chord[k] * (1 + 0.002 * Math.sin(t * 0.3 + k)) / SAMPLE_RATE;
				double swell = 0.55 + 0.45 * Math.sin(t * (0.07 + 0.031 * k) + k * 1.7);
				sum += (Math.sin(padPhase[k]) + 0.25 * Math.sin(padPhase[k] * 2)) * swell;
			}
			out += sum / Math.max(1, chord.length) * 0.5 * pad;
		}

		for (Iterator<Voice> it = voices.iterator(); it.hasNext();) {
			Voice v = it.next();
			if (v.delay > 0) {
				v.delay -= dt;
				continue;
			}
			out += v.next(this);
			v.age += dt;
			if (v.age >= v.length) {
				it.remove();
			}
		}
		return out * 0.8;
	}

	/** A bird call: two to six chirps in a row, sometimes rising, sometimes falling. */
	private void addBirdCall() {
		int chirps = 2 + (int) (random() * 5);
		double base = 2400 + random() * 2200;
		boolean rising = random() < 0.5;
		double volume = (0.05 + random() * 0.06) * birds;
		double gap = 0.06 + random() * 0.08;
		double length = 0.05 + random() * 0.08;
		for (int k = 0; k < chirps; k++) {
			double from = rising ? base : base + 900;
			double to = rising ? base + 900 : base;
			voices.add(new Chirp(k * (length + gap), length, from, to, volume));
		}
	}

	/** Fast random number between -1 and 1 (xorshift; java.util.Random is slower than needed for sound). */
	private double noise() {
		return random() * 2 - 1;
	}

	private double random() {
		seed ^= seed << 13;
		seed ^= seed >>> 7;
		seed ^= seed << 17;
		return (seed >>> 11) * 0x1.0p-53;
	}
}
