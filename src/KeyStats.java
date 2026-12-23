import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * How well you know each character: how often you typed it right, how often you missed it, and
 * how long it took you. The weak-key coach uses this to put more of your weak characters into
 * levels, and the stats screen draws it as a keyboard heat map.
 */
final class KeyStats {
	/** A character needs this many tries before the coach judges it. */
	static final int MIN_TRIES = 4;
	static final double MAX_WEIGHT = 5;

	/** For each character: {right, missed, timed, total milliseconds of the timed ones}. */
	private final Map<Character, long[]> stats = new TreeMap<>();

	private long[] entry(char c) {
		long[] e = stats.get(c);
		if (e == null) {
			e = new long[4];
			stats.put(c, e);
		}
		return e;
	}

	/** Typed c correctly; seconds is how long it took, or a negative number when unknown (the first key). */
	void hit(char c, double seconds) {
		long[] e = entry(c);
		e[0]++;
		if (seconds >= 0) {
			e[2]++;
			e[3] += Math.round(seconds * 1000);
		}
	}

	/** Pressed the wrong key while c was wanted. */
	void miss(char c) {
		entry(c)[1]++;
	}

	int hits(char c) {
		long[] e = stats.get(c);
		return e == null ? 0 : (int) e[0];
	}

	int misses(char c) {
		long[] e = stats.get(c);
		return e == null ? 0 : (int) e[1];
	}

	int tries(char c) {
		return hits(c) + misses(c);
	}

	/** Average seconds to type c, or -1 if never timed. */
	double seconds(char c) {
		long[] e = stats.get(c);
		return e == null || e[2] == 0 ? -1 : e[3] / 1000.0 / e[2];
	}

	long totalHits() {
		long total = 0;
		for (long[] e : stats.values()) {
			total += e[0];
		}
		return total;
	}

	long totalMisses() {
		long total = 0;
		for (long[] e : stats.values()) {
			total += e[1];
		}
		return total;
	}

	/** Average seconds per key over every character. */
	double averageSeconds() {
		long timed = 0;
		long millis = 0;
		for (long[] e : stats.values()) {
			timed += e[2];
			millis += e[3];
		}
		return timed == 0 ? -1 : millis / 1000.0 / timed;
	}

	/**
	 * How much the coach wants c: 1 for a key you know (or have not tried enough), up to MAX_WEIGHT
	 * for one you often miss or type slowly.
	 */
	double weight(char c) {
		int tries = tries(c);
		if (tries < MIN_TRIES) {
			return 1;
		}
		double missRate = misses(c) / (double) tries;
		double slow = 0;
		double mine = seconds(c);
		double all = averageSeconds();
		if (mine > 0 && all > 0) {
			slow = Math.max(0, mine / all - 1);
		}
		return Math.min(MAX_WEIGHT, 1 + 5 * missRate + 2 * slow);
	}

	/** Up to count of your weakest characters, worst first; only characters that are clearly weak. */
	List<Character> weakest(int count) {
		List<Character> weak = new ArrayList<>();
		for (char c : stats.keySet()) {
			if (weight(c) > 1.3) {
				weak.add(c);
			}
		}
		Collections.sort(weak, (a, b) -> Double.compare(weight(b), weight(a)));
		return weak.size() > count ? new ArrayList<>(weak.subList(0, count)) : weak;
	}

	boolean isEmpty() {
		return stats.isEmpty();
	}

	void clear() {
		stats.clear();
	}

	/** Saved as "code:right:missed:timed:millis" entries separated by ';'. */
	String encode() {
		StringBuilder text = new StringBuilder();
		for (Map.Entry<Character, long[]> e : stats.entrySet()) {
			long[] v = e.getValue();
			text.append(text.length() == 0 ? "" : ";").append((int) e.getKey().charValue()).append(':').append(v[0])
					.append(':').append(v[1]).append(':').append(v[2]).append(':').append(v[3]);
		}
		return text.toString();
	}

	/** Reads what encode wrote; broken entries are skipped. */
	void decode(String text) {
		stats.clear();
		if (text == null) {
			return;
		}
		for (String item : text.split(";")) {
			String[] parts = item.trim().split(":");
			if (parts.length != 5) {
				continue;
			}
			try {
				int code = Integer.parseInt(parts[0]);
				long[] v = new long[4];
				for (int i = 0; i < 4; i++) {
					v[i] = Math.max(0, Long.parseLong(parts[i + 1]));
				}
				if (code > ' ' && code <= Character.MAX_VALUE) {
					stats.put((char) code, v);
				}
			} catch (NumberFormatException e) {
				// skip a broken entry
			}
		}
	}
}
