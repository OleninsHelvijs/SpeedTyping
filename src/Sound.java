import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Plays the background sound of the current world on its own thread, with the sound effects mixed
 * on top. When the world changes, the old sound fades out while the new one fades in.
 *
 * If the computer has no sound device (or it is busy), the game simply stays silent.
 */
final class Sound {
	private static final double FADE_SECONDS = 1.5;
	private static final int BLOCK = 512;
	/** Overall loudness at volume 10: background sound should stay in the background. */
	private static final double MASTER = 1.3;
	/** Effects relative to the background. */
	private static final double EFFECTS = 0.8;
	/** Background level while a level is paused, relative to normal. */
	private static final double PAUSED_AMBIENT = 0.3;

	private final AudioFormat format = new AudioFormat(Ambience.SAMPLE_RATE, 16, 1, true, false);
	private final Thread thread;
	private volatile boolean running = true;
	private volatile boolean available;
	private volatile Theme wanted;
	/** 0 to 1, already including on/off. */
	private volatile double targetVolume;
	private volatile boolean ambientOn = true;
	/** While a level is paused, the background fades down; effects are unchanged. */
	private volatile boolean ambientDucked;
	private volatile boolean effectsOn = true;
	/** Effects asked for since the last block: {kind, pitch}. */
	private final ConcurrentLinkedQueue<Object[]> requests = new ConcurrentLinkedQueue<>();

	Sound() {
		thread = new Thread(this::run, "Speed Typing sound");
		thread.setDaemon(true);
		thread.setPriority(Thread.NORM_PRIORITY + 2);
		thread.start();
	}

	/** Fades the background down while paused (and back up after); effects keep playing. */
	void setAmbientDucked(boolean ducked) {
		ambientDucked = ducked;
	}

	/** Background level to fade towards: silent when off, quieter while paused. */
	static double ambientTarget(boolean ambientOn, boolean ducked) {
		return ambientOn ? (ducked ? PAUSED_AMBIENT : 1) : 0;
	}

	/** Which world's sound to play; null for silence. Cheap to call every frame. */
	void play(Theme theme) {
		wanted = theme;
	}

	/** volume 0 to GameState.MAX_VOLUME; the switches turn the background and the effects on or off. */
	void setVolume(boolean ambient, boolean effects, int volume) {
		ambientOn = ambient;
		effectsOn = effects;
		targetVolume = ambient || effects ? Math.max(0, Math.min(1, volume / (double) GameState.MAX_VOLUME)) : 0;
	}

	/** Plays a sound effect once (ignored while effects are off or there is no sound device). */
	void effect(Sfx kind, double pitch) {
		if (available && effectsOn && targetVolume > 0 && requests.size() < 16) {
			requests.add(new Object[] { kind, pitch });
		}
	}

	/** False when no sound device could be opened. */
	boolean isAvailable() {
		return available;
	}

	void close() {
		running = false;
	}

	private void run() {
		SourceDataLine line;
		try {
			line = AudioSystem.getSourceDataLine(format);
			line.open(format, Ambience.SAMPLE_RATE / 10 * 2); // about 0.1 s queued, so effects follow the keys closely
			line.start();
		} catch (Exception | LinkageError e) {
			System.err.println("No sound: " + e);
			return;
		}
		available = true;
		Theme playing = null;
		Ambience current = null;
		Ambience fading = null;
		double fade = 1;
		double volume = 0;
		float[] a = new float[BLOCK];
		float[] b = new float[BLOCK];
		List<int[]> playingPositions = new ArrayList<>();
		List<float[]> playingEffects = new ArrayList<>();
		double ambientLevel = 1;
		byte[] bytes = new byte[BLOCK * 2];
		long seed = System.nanoTime();
		try {
			while (running) {
				Theme next = wanted;
				if (next != playing) {
					fading = current;
					current = next == null ? null : new Ambience(next, seed++);
					playing = next;
					fade = fading == null ? 1 : 0;
				}
				for (Object[] request = requests.poll(); request != null; request = requests.poll()) {
					playingEffects.add(((Sfx) request[0]).render((Double) request[1]));
					playingPositions.add(new int[] { 0 });
				}
				// While muted, skip making sound at all.
				boolean silent = targetVolume == 0 && volume < 0.0001;
				if (current != null && !silent) {
					current.render(a, BLOCK);
				}
				if (fading != null && !silent) {
					fading.render(b, BLOCK);
				}
				double step = 1.0 / (FADE_SECONDS * Ambience.SAMPLE_RATE);
				for (int i = 0; i < BLOCK; i++) {
					// Fades and volume changes move a little every sample, so nothing clicks.
					volume += (targetVolume - volume) * 0.0005;
					fade = Math.min(1, fade + step);
					ambientLevel += (ambientTarget(ambientOn, ambientDucked) - ambientLevel) * 0.0005;
					double x = silent ? 0
							: ((current != null ? a[i] * fade : 0) + (fading != null ? b[i] * (1 - fade) : 0)) * ambientLevel;
					for (int k = 0; k < playingEffects.size(); k++) {
						int[] at = playingPositions.get(k);
						float[] fx = playingEffects.get(k);
						if (at[0] < fx.length) {
							x += fx[at[0]++] * EFFECTS;
						}
					}
					int s = (int) Math.round(Math.max(-1, Math.min(1, x * volume * MASTER)) * 32767);
					bytes[2 * i] = (byte) s;
					bytes[2 * i + 1] = (byte) (s >> 8);
				}
				if (fade >= 1) {
					fading = null;
				}
				Iterator<float[]> fx = playingEffects.iterator();
				Iterator<int[]> at = playingPositions.iterator();
				while (fx.hasNext()) {
					float[] effect = fx.next();
					if (at.next()[0] >= effect.length) {
						fx.remove();
						at.remove();
					}
				}
				line.write(bytes, 0, bytes.length); // waits while the queue is full, which paces this loop
			}
		} finally {
			line.stop();
			line.close();
		}
	}
}
