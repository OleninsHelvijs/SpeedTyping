import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The 100 levels: 10 worlds of 10 levels each.
 *
 * Each world practises one set of characters (focus) and mixes in characters from earlier worlds
 * (review). Worlds get harder by where the keys are on the keyboard (home row, top row, bottom
 * row, numbers) and by what you have to press (capitals and symbols need Shift). Which keys those
 * are depends on the keyboard Layout. Inside a world, every level is a bit longer and the Expert
 * timer a bit tighter, and the last level of every world is a boss level: a chase.
 *
 * The characters are picked at random every time a level starts. To change the worlds, edit
 * Layout.worlds.
 */
final class LevelDefinition {
	/** Level 1 of a world has this many characters; each next level in the world adds one. */
	static final int FIRST_LEVEL_KEYS = 10;
	/** At least this share of the characters come from the world's own set. */
	static final double FOCUS_SHARE = 0.7;
	/** On a boss level the chaser starts this many keys behind you. */
	static final double CHASE_HEAD_START = 3.5;

	private static final Map<Layout, List<LevelDefinition>> LEVELS = new EnumMap<>(Layout.class);
	private static volatile Layout layout = Layout.US;

	final int number;
	final int world;
	/** Position inside the world, 1 to 10. */
	final int stage;
	final String worldName;
	final String focusLabel;
	final Theme theme;
	final Layout keyboard;
	/** Characters this level practises. */
	final String focus;
	/** Characters from earlier worlds mixed in; empty means every key comes from focus. */
	final String review;
	final int keyCount;
	/** Expert time limit: 3 seconds per key on the first level of a world, 2.1 on the last. */
	final int expertSeconds;
	/** The last level of each world: something chases you instead of a timer. */
	final boolean boss;

	private LevelDefinition(int number, int world, int stage, Object[] row, Layout keyboard) {
		this.number = number;
		this.world = world;
		this.stage = stage;
		this.worldName = (String) row[0];
		this.focus = (String) row[1];
		this.review = (String) row[2];
		this.focusLabel = (String) row[3];
		this.theme = (Theme) row[4];
		this.keyboard = keyboard;
		this.keyCount = FIRST_LEVEL_KEYS + stage - 1;
		this.expertSeconds = (int) Math.ceil(keyCount * (3.0 - 0.1 * (stage - 1)));
		this.boss = stage == GameState.LEVELS_PER_WORLD;
	}

	/** Switches every level to the keys of another keyboard layout. Progress is not affected. */
	static void useLayout(Layout newLayout) {
		layout = newLayout;
	}

	static Layout layout() {
		return layout;
	}

	static synchronized List<LevelDefinition> all(Layout keyboard) {
		List<LevelDefinition> levels = LEVELS.get(keyboard);
		if (levels == null) {
			levels = new ArrayList<>();
			Object[][] worlds = keyboard.worlds();
			for (int w = 0; w < worlds.length; w++) {
				for (int stage = 1; stage <= GameState.LEVELS_PER_WORLD; stage++) {
					levels.add(new LevelDefinition(levels.size() + 1, w + 1, stage, worlds[w], keyboard));
				}
			}
			levels = Collections.unmodifiableList(levels);
			LEVELS.put(keyboard, levels);
		}
		return levels;
	}

	static List<LevelDefinition> all() {
		return all(layout);
	}

	static LevelDefinition get(int number) {
		return all().get(number - 1);
	}

	static LevelDefinition firstOfWorld(int world) {
		return get(GameState.firstLevelOf(world));
	}

	/** The key to hold for c on this level's layout ("Shift", "AltGr"...), or null. */
	String modifier(char c) {
		return keyboard.modifier(c);
	}

	int focusKeys() {
		return review.isEmpty() ? keyCount : (int) Math.ceil(keyCount * FOCUS_SHARE);
	}

	/** How fast the chaser runs on a boss level, in keys per second: faster in later worlds. */
	double chaseKeysPerSecond(Difficulty difficulty) {
		return (0.9 + 0.08 * (world - 1)) * difficulty.chaseSpeed;
	}

	/** What chases you on this world's boss level. */
	String chaserName() {
		return Chaser.name(theme);
	}

	/** Picks a new random set of keys for one attempt at this level. */
	List<Character> generateKeys(Random random) {
		return generateKeys(random, null);
	}

	/**
	 * Picks a new random set of keys. With a coach, characters you often miss or type slowly come
	 * up more often (but the level still practises its own characters, as without the coach).
	 */
	List<Character> generateKeys(Random random, KeyStats coach) {
		// Decide which positions use a review character, then fill every position.
		List<Boolean> fromFocus = new ArrayList<>();
		int focusCount = focusKeys();
		for (int i = 0; i < keyCount; i++) {
			fromFocus.add(i < focusCount);
		}
		Collections.shuffle(fromFocus, random);

		List<Character> keys = new ArrayList<>();
		char previous = 0;
		for (boolean focusKey : fromFocus) {
			char next = pick(focusKey ? focus : review, previous, random, coach);
			keys.add(next);
			previous = next;
		}
		return keys;
	}

	/** One character from pool, never the same as previous (if the pool has more than one). */
	private static char pick(String pool, char previous, Random random, KeyStats coach) {
		double total = 0;
		for (int i = 0; i < pool.length(); i++) {
			char c = pool.charAt(i);
			if (c != previous || pool.length() == 1) {
				total += coach == null ? 1 : coach.weight(c);
			}
		}
		double r = random.nextDouble() * total;
		char last = pool.charAt(0);
		for (int i = 0; i < pool.length(); i++) {
			char c = pool.charAt(i);
			if (c != previous || pool.length() == 1) {
				r -= coach == null ? 1 : coach.weight(c);
				last = c;
				if (r < 0) {
					return c;
				}
			}
		}
		return last;
	}
}
