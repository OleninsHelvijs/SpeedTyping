import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The 10 levels. Each level has a set of NEW characters it practises (focus) and characters from
 * earlier levels it mixes in (review). The keys are picked at random every time a level starts:
 * 7 focus characters and 3 review characters, never the same character twice in a row.
 *
 * Levels get harder by where the keys are on a standard QWERTY keyboard (home row, then the top
 * and bottom rows, then the number row) and by what you have to press (capitals and symbols need Shift).
 * To change a level, edit LEVELS below.
 */
final class LevelDefinition {
	static final int KEYS_PER_LEVEL = 10;
	static final int FOCUS_KEYS = 7;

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

	private static final List<LevelDefinition> LEVELS = Collections.unmodifiableList(java.util.Arrays.asList(
			new LevelDefinition(1, "Home row", "lvl1.png", HOME_ROW, ""),
			new LevelDefinition(2, "Top row", "lvl2.png", TOP_ROW, HOME_ROW),
			new LevelDefinition(3, "Bottom row", "lvl3.jpg", BOTTOM_ROW, HOME_ROW + TOP_ROW),
			new LevelDefinition(4, "Numbers", "lvl4.png", DIGITS, LETTERS),
			new LevelDefinition(5, "Capitals", "lvl5.png", CAPITALS, LETTERS),
			new LevelDefinition(6, "Mixed letters", "lvl6.png", LETTERS + CAPITALS + DIGITS, ""),
			new LevelDefinition(7, "Punctuation", "lvl7.png", PUNCTUATION, LETTERS + CAPITALS),
			new LevelDefinition(8, "Shift + numbers", "lvl8.png", SHIFT_NUMBERS, DIGITS + PUNCTUATION),
			new LevelDefinition(9, "Symbols", "lvl9.png", SHIFT_SYMBOLS, SHIFT_NUMBERS + PUNCTUATION),
			new LevelDefinition(10, "Everything", "lvl10.jpg", EVERYTHING, "")));

	final int number;
	final String name;
	final String background;
	/** Characters this level practises. */
	final String focus;
	/** Characters from earlier levels mixed in; empty means every key comes from focus. */
	final String review;

	private LevelDefinition(int number, String name, String background, String focus, String review) {
		this.number = number;
		this.name = name;
		this.background = background;
		this.focus = focus;
		this.review = review;
	}

	static List<LevelDefinition> all() {
		return LEVELS;
	}

	static LevelDefinition get(int number) {
		return LEVELS.get(number - 1);
	}

	/** Picks a new random set of keys for one attempt at this level. */
	List<Character> generateKeys(Random random) {
		// Decide which positions use a review character, then fill every position.
		List<Boolean> fromFocus = new ArrayList<>();
		int focusCount = review.isEmpty() ? KEYS_PER_LEVEL : FOCUS_KEYS;
		for (int i = 0; i < KEYS_PER_LEVEL; i++) {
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
