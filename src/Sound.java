import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Plays the background sound of the current world on its own thread. When the world changes,
 * the old sound fades out while the new one fades in.
 *
 * If the computer has no sound device (or it is busy), the game simply stays silent.
 */
final class Sound {
	private static final double FADE_SECONDS = 1.5;
	private static final int BLOCK = 512;
	/** Overall loudness at volume 10: background sound should stay in the background. */
	private static final double MASTER = 1.3;

	private final AudioFormat format = new AudioFormat(Ambience.SAMPLE_RATE, 16, 1, true, false);
	private final Thread thread;
	private volatile boolean running = true;
	private volatile boolean available;
	private volatile Theme wanted;
	/** 0 to 1, already including on/off. */
	private volatile double targetVolume;

	Sound() {
		thread = new Thread(this::run, "Speed Typing sound");
		thread.setDaemon(true);
		thread.setPriority(Thread.NORM_PRIORITY + 2);
		thread.start();
	}

	/** Which world's sound to play; null for silence. Cheap to call every frame. */
	void play(Theme theme) {
		wanted = theme;
	}

	/** volume 0 to GameState.MAX_VOLUME. */
	void setVolume(boolean on, int volume) {
		targetVolume = on ? Math.max(0, Math.min(1, volume / (double) GameState.MAX_VOLUME)) : 0;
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
			line.open(format, Ambience.SAMPLE_RATE / 5 * 2); // about 0.2 s of sound queued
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
					double x = silent ? 0 : (current != null ? a[i] * fade : 0) + (fading != null ? b[i] * (1 - fade) : 0);
					int s = (int) Math.round(Math.max(-1, Math.min(1, x * volume * MASTER)) * 32767);
					bytes[2 * i] = (byte) s;
					bytes[2 * i + 1] = (byte) (s >> 8);
				}
				if (fade >= 1) {
					fading = null;
				}
				line.write(bytes, 0, bytes.length); // waits while the queue is full, which paces this loop
			}
		} finally {
			line.stop();
			line.close();
		}
	}
}
