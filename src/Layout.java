import java.text.Normalizer;
import java.util.Locale;

/**
 * Keyboard layouts the game knows (issue #8). A layout decides which keys count as the home,
 * top and bottom rows, which characters need Shift or AltGr, and which extra letters the
 * language has (Latvian, German, French).
 *
 * The game compares the character you type, not the key, so set the same layout in Windows.
 */
enum Layout {
	US("English (QWERTY)", "",
			new String[] { "1234567890-=", "qwertyuiop[]\\", "asdfghjkl;'", "zxcvbnm,./" },
			new String[] { "!@#$%^&*()_+", "QWERTYUIOP{}|", "ASDFGHJKL:\"", "ZXCVBNM<>?" },
			"asdfghjkl", "qwertyuiop", "zxcvbnm", "1234567890", ",./;[]-=", "!@#$%&*()", "Shift + numbers",
			"_+{}:<>?|", "", ""),
	LATVIAN("Latvian (QWERTY)", "\u0101\u010d\u0113\u0123\u012b\u0137\u013c\u0146\u0161\u016b\u017e",
			new String[] { "1234567890-=", "qwertyuiop[]\\", "asdfghjkl;'", "zxcvbnm,./" },
			new String[] { "!@#$%^&*()_+", "QWERTYUIOP{}|", "ASDFGHJKL:\"", "ZXCVBNM<>?" },
			"asdfghjkl", "qwertyuiop", "zxcvbnm", "1234567890", ",./;[]-=", "!@#$%&*()", "Shift + numbers",
			"_+{}:<>?|", "\u0101\u010d\u0113\u0123\u012b\u0137\u013c\u0146\u0161\u016b\u017e", "Latvian letters"),
	GERMAN("German (QWERTZ)", "",
			new String[] { "1234567890\u00df", "qwertzuiop\u00fc+", "asdfghjkl\u00f6\u00e4#", "<yxcvbnm,.-" },
			new String[] { "!\"\u00a7$%&/()=?", "QWERTZUIOP\u00dc*", "ASDFGHJKL\u00d6\u00c4'", ">YXCVBNM;:_" },
			"asdfghjkl", "qwertzuiop", "yxcvbnm", "1234567890", ",.-#+<", "!\"\u00a7$%&/()=", "Shift + numbers",
			"_;:*>?'", "\u00e4\u00f6\u00fc\u00df", "Umlauts"),
	FRENCH("French (AZERTY)", "",
			new String[] { "&\u00e9\"'(-\u00e8_\u00e7\u00e0)=", "azertyuiop^$", "qsdfghjklm\u00f9*", "<wxcvbn,;:!" },
			new String[] { "1234567890\u00b0+", "AZERTYUIOP\u00a8\u00a3", "QSDFGHJKLM%\u00b5", ">WXCVBN?./\u00a7" },
			"qsdfghjklm", "azertyuiop", "wxcvbn", "1234567890", ",;:!=)*$", "&\"'(-_", "Number row symbols",
			"?./%+\u00b0\u00a3\u00b5\u00a7", "\u00e9\u00e8\u00e0\u00e7\u00f9", "Accents");

	final String label;
	/** Letters typed with AltGr (their capitals with AltGr + Shift). */
	private final String altGr;
	/** The keyboard, row by row from the number row down: what each key types alone and with Shift. */
	final String[] rows;
	final String[] shiftedRows;
	final String home;
	final String top;
	final String bottom;
	final String digits;
	/** Symbols typed without Shift. */
	final String punctuation;
	/** The symbols on the number row. */
	final String rowSymbols;
	final String rowSymbolsName;
	/** Other symbols. Dead keys (^ ` ~ and on some layouts ' ") are left out: they type nothing on their own. */
	final String symbols;
	/** The language's own letters, practised in world 6; empty for English. */
	final String extra;
	final String extraName;

	Layout(String label, String altGr, String[] rows, String[] shiftedRows, String home, String top, String bottom,
			String digits, String punctuation, String rowSymbols, String rowSymbolsName, String symbols, String extra,
			String extraName) {
		this.label = label;
		this.altGr = altGr;
		this.rows = rows;
		this.shiftedRows = shiftedRows;
		this.home = home;
		this.top = top;
		this.bottom = bottom;
		this.digits = digits;
		this.punctuation = punctuation;
		this.rowSymbols = rowSymbols;
		this.rowSymbolsName = rowSymbolsName;
		this.symbols = symbols;
		this.extra = extra;
		this.extraName = extraName;
	}

	String letters() {
		return home + top + bottom;
	}

	String capitals() {
		return letters().toUpperCase(Locale.ROOT);
	}

	/** The key you hold with c, shown as a hint in the game: "Shift", "AltGr", "AltGr + Shift" or null for none. */
	String modifier(char c) {
		for (int r = 0; r < rows.length; r++) {
			if (rows[r].indexOf(c) >= 0) {
				return null;
			}
			if (shiftedRows[r].indexOf(c) >= 0) {
				return "Shift";
			}
		}
		if (altGr.indexOf(c) >= 0) {
			return "AltGr";
		}
		if (altGr.toUpperCase(Locale.ROOT).indexOf(c) >= 0) {
			return "AltGr + Shift";
		}
		return null;
	}

	/** Whether c can be typed on this layout without a dead key. */
	boolean canType(char c) {
		for (int r = 0; r < rows.length; r++) {
			if (rows[r].indexOf(c) >= 0 || shiftedRows[r].indexOf(c) >= 0) {
				return true;
			}
		}
		return altGr.indexOf(c) >= 0 || altGr.toUpperCase(Locale.ROOT).indexOf(c) >= 0;
	}

	/** The key that types c, named by what it types alone (so 'A' and 'a' are the same key). 0 if unknown. */
	char keyFor(char c) {
		for (int r = 0; r < rows.length; r++) {
			if (rows[r].indexOf(c) >= 0) {
				return c;
			}
			int i = shiftedRows[r].indexOf(c);
			if (i >= 0) {
				return rows[r].charAt(i);
			}
		}
		if (altGr.indexOf(c) >= 0 || altGr.toUpperCase(Locale.ROOT).indexOf(c) >= 0) {
			String plain = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).toLowerCase(Locale.ROOT);
			return plain.charAt(0);
		}
		return 0;
	}

	/** Every character on this layout's keys that a level could ask for. */
	String everything() {
		return letters() + capitals() + digits + punctuation + rowSymbols + symbols + extra;
	}

	Layout next() {
		return values()[(ordinal() + 1) % values().length];
	}

	/** One row per world: name, characters it practises, characters mixed in, short label, look. */
	Object[][] worlds() {
		String letters = letters();
		String capitals = capitals();
		Object[] sixth = extra.isEmpty()
				? new Object[] { "Mixed letters", letters + capitals + digits, "", "letters, capitals and numbers", Theme.SUNSET }
				: new Object[] { extraName, extra, letters, label(extra), Theme.SUNSET };
		return new Object[][] {
				{ "Home row", home, "", label(home), Theme.MEADOW },
				{ "Top row", top, home, label(top), Theme.BEACH },
				{ "Bottom row", bottom, home + top, label(bottom), Theme.FOREST },
				{ "Numbers", digits, letters, label(digits), Theme.DESERT },
				{ "Capitals", capitals, letters, capitals.charAt(0) + " to " + capitals.charAt(capitals.length() - 1)
						+ " with Shift", Theme.SNOW },
				sixth,
				{ "Punctuation", punctuation, letters + capitals, label(punctuation), Theme.CITY },
				{ rowSymbolsName, rowSymbols, digits + punctuation, label(rowSymbols), Theme.MOUNTAINS },
				{ "Symbols", symbols, rowSymbols + punctuation, label(symbols), Theme.NIGHT },
				{ "Everything", everything(), "", "every character so far", Theme.SPACE },
		};
	}

	/** The characters with spaces between them, plus the key to hold if they all need the same one. */
	private String label(String chars) {
		StringBuilder text = new StringBuilder();
		String common = modifier(chars.charAt(0));
		for (int i = 0; i < chars.length(); i++) {
			text.append(i == 0 ? "" : " ").append(chars.charAt(i));
			String m = modifier(chars.charAt(i));
			if (common != null && !common.equals(m)) {
				common = null;
			}
		}
		return common == null ? text.toString() : text + "  (" + common + ")";
	}
}
