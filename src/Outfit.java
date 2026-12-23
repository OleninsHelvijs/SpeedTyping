import java.awt.Color;

/**
 * What the runner wears: a colour, a hat, something round the neck and something on the back.
 * Items unlock with the stars you collect. Stickman draws them.
 */
final class Outfit {
	enum Slot {
		COLOUR("Colour", new String[] { "Classic", "Ocean", "Forest", "Ruby", "Royal", "Gold" },
				new int[] { 0, 10, 30, 60, 100, 200 }),
		HAT("Hat", new String[] { "None", "Cap", "Headband", "Party hat", "Top hat", "Wizard hat", "Crown" },
				new int[] { 0, 5, 20, 45, 80, 130, 250 }),
		NECK("Neck", new String[] { "None", "Scarf", "Bow tie", "Medal" }, new int[] { 0, 15, 50, 150 }),
		BACK("Back", new String[] { "None", "Backpack", "Cape", "Jetpack", "Wings" }, new int[] { 0, 25, 70, 180, 300 });

		final String label;
		final String[] items;
		/** Stars needed for each item. */
		final int[] cost;

		Slot(String label, String[] items, int[] cost) {
			this.label = label;
			this.items = items;
			this.cost = cost;
		}
	}

	static final Outfit PLAIN = new Outfit(0, 0, 0, 0);

	/** Line colours for COLOUR; null means black on light scenery and white on dark. */
	private static final Color[] COLOURS = { null, new Color(40, 130, 235), new Color(30, 150, 70),
			new Color(215, 40, 60), new Color(130, 60, 200), new Color(235, 170, 20) };

	private final int[] items = new int[Slot.values().length];

	Outfit(int colour, int hat, int neck, int back) {
		set(Slot.COLOUR, colour);
		set(Slot.HAT, hat);
		set(Slot.NECK, neck);
		set(Slot.BACK, back);
	}

	Outfit copy() {
		return new Outfit(items[0], items[1], items[2], items[3]);
	}

	int get(Slot slot) {
		return items[slot.ordinal()];
	}

	/** Out-of-range items become 0 (none). */
	void set(Slot slot, int item) {
		items[slot.ordinal()] = item >= 0 && item < slot.items.length ? item : 0;
	}

	Color colour() {
		return COLOURS[get(Slot.COLOUR)];
	}

	/** Saved as four numbers, e.g. "1,0,2,0". */
	String encode() {
		return items[0] + "," + items[1] + "," + items[2] + "," + items[3];
	}

	static Outfit decode(String text) {
		Outfit outfit = new Outfit(0, 0, 0, 0);
		if (text == null) {
			return outfit;
		}
		String[] parts = text.split(",");
		for (int i = 0; i < parts.length && i < Slot.values().length; i++) {
			try {
				outfit.set(Slot.values()[i], Integer.parseInt(parts[i].trim()));
			} catch (NumberFormatException e) {
				// keep none
			}
		}
		return outfit;
	}
}
