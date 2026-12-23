import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The 100 levels: 10 worlds of 10 levels each.
 *
 * Each world practises one set of characters (focus) and mixes in characters from earlier worlds
 * (review). Worlds get harder by where the keys are on a standard QWERTY keyboard (home row, top
 * row, bottom row, numbers) and by what you have to press (capitals and symbols need Shift).
 * Inside a world, every level is a bit longer and the Expert timer a bit tighter.
 *
 * The characters are picked at random every time a level starts. To change the worlds, edit WORLDS.
 */
final class LevelDefinition {
	/** Level 1 of a world has this many characters; each next level in the world adds one. */
	static final int FIRST_LEVEL_KEYS = 10;
	/** At least this share of the characters come from the world's own set. */
	static final double FOCUS_SHARE = 0.7;

	// Keyboard rows on a standard QWERTY layout.
	static final String HOME_ROW = "asdfghjkl";
	static final String TOP_ROW = "qwertyuiop";
	static final String BOTTOM_ROW = "zxcvbnm";
	static final String LETTERS = HOME_ROW + TOP_ROW + BOTTOM_ROW;
	static final String CAPITALS = LETTERS.toUpperCase();
	static final String DIGITS = "1234567890";
	/** Symbols typed without Shift. */
	static final String PUNCTUATION = ",./;[]-=";
	/** Shift + number row. ^ is left out: on many European layouts it is a dead key. */
	static final String SHIFT_NUMBERS = "!@#$%&*()";
	/** Other Shift symbols. ' " ` ~ are left out: they are dead keys on some layouts (e.g. Latvian). */
	static final String SHIFT_SYMBOLS = "_+{}:<>?|";
	static final String EVERYTHING = LETTERS + CAPITALS + DIGITS + PUNCTUATION + SHIFT_NUMBERS + SHIFT_SYMBOLS;

	/** One row per world: name, characters it practises, characters mixed in, short label, look. */
	private static final Object[][] WORLDS = {
			{ "Home row", HOME_ROW, "", "a s d f g h j k l", Theme.MEADOW },
			{ "Top row", TOP_ROW, HOME_ROW, "q w e r t y u i o p", Theme.BEACH },
			{ "Bottom row", BOTTOM_ROW, HOME_ROW + TOP_ROW, "z x c v b n m", Theme.FOREST },
			{ "Numbers", DIGITS, LETTERS, "1 2 3 4 5 6 7 8 9 0", Theme.DESERT },
			{ "Capitals", CAPITALS, LETTERS, "A to Z with Shift", Theme.SNOW },
			{ "Mixed letters", LETTERS + CAPITALS + DIGITS, "", "letters, capitals and numbers", Theme.SUNSET },
			{ "Punctuation", PUNCTUATION, LETTERS + CAPITALS, ", . / ; [ ] - =", Theme.CITY },
			{ "Shift + numbers", SHIFT_NUMBERS, DIGITS + PUNCTUATION, "! @ # $ % & * ( )", Theme.MOUNTAINS },
			{ "Symbols", SHIFT_SYMBOLS, SHIFT_NUMBERS + PUNCTUATION, "_ + { } : < > ? |", Theme.NIGHT },
			{ "Everything", EVERYTHING, "", "every character so far", Theme.SPACE },
	};

	private static final List<LevelDefinition> LEVELS;

	static {
		List<LevelDefinition> levels = new ArrayList<>();
		for (int w = 0; w < WORLDS.length; w++) {
			for (int stage = 1; stage <= GameState.LEVELS_PER_WORLD; stage++) {
				levels.add(new LevelDefinition(levels.size() + 1, w + 1, stage, WORLDS[w]));
			}
		}
		LEVELS = Collections.unmodifiableList(levels);
	}

	final int number;
	final int world;
	/** Position inside the world, 1 to 10. */
	final int stage;
	final String worldName;
	final String focusLabel;
	final Theme theme;
	/** Characters this level practises. */
	final String focus;
	/** Characters from earlier worlds mixed in; empty means every key comes from focus. */
	final String review;
	final int keyCount;
	/** Expert time limit: 3 seconds per key on the first level of a world, 2.1 on the last. */
	final int expertSeconds;

	private LevelDefinition(int number, int world, int stage, Object[] row) {
		this.number = number;
		this.world = world;
		this.stage = stage;
		this.worldName = (String) row[0];
		this.focus = (String) row[1];
		this.review = (String) row[2];
		this.focusLabel = (String) row[3];
		this.theme = (Theme) row[4];
		this.keyCount = FIRST_LEVEL_KEYS + stage - 1;
		this.expertSeconds = (int) Math.ceil(keyCount * (3.0 - 0.1 * (stage - 1)));
	}

	static List<LevelDefinition> all() {
		return LEVELS;
	}

	static LevelDefinition get(int number) {
		return LEVELS.get(number - 1);
	}

	static LevelDefinition firstOfWorld(int world) {
		return get(GameState.firstLevelOf(world));
	}

	/** Whether a character needs Shift on a standard US/UK-style layout (shown as a hint in the game). */
	static boolean needsShift(char c) {
		return CAPITALS.indexOf(c) >= 0 || SHIFT_NUMBERS.indexOf(c) >= 0 || SHIFT_SYMBOLS.indexOf(c) >= 0;
	}

	int focusKeys() {
		return review.isEmpty() ? keyCount : (int) Math.ceil(keyCount * FOCUS_SHARE);
	}

	/** Picks a new random set of keys for one attempt at this level. */
	List<Character> generateKeys(Random random) {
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
			String pool = focusKey ? focus : review;
			char next;
			do {
				next = pool.charAt(random.nextInt(pool.length()));
			} while (next == previous && pool.length() > 1);
			keys.add(next);
			previous = next;
		}
		return keys;
	}
}
