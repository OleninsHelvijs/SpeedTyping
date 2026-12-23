import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What makes each level different: its background picture and the keys to type.
 * To change a level or add one, edit LEVELS below (and GameState.LEVEL_COUNT when adding).
 */
final class LevelDefinition {

	/** One key to type: the text shown on screen and the key code that counts as correct. */
	static final class Key {
		final String label;
		final int keyCode;

		Key(String label, int keyCode) {
			this.label = label;
			this.keyCode = keyCode;
		}
	}

	private static final List<LevelDefinition> LEVELS = Collections.unmodifiableList(Arrays.asList(
			new LevelDefinition(1, "lvl1.png", "x h s l f u o k g j"),
			new LevelDefinition(2, "lvl2.png", "z 1 0 g n r q p 4 v"),
			new LevelDefinition(3, "lvl3.jpg", "/ 1 = - y r F1 f ; v"),
			new LevelDefinition(4, "lvl4.png", "F9 c o a q ] g 5 0 ["),
			new LevelDefinition(5, "lvl5.png", "z 1 F5 p m r s ; 4 2"),
			new LevelDefinition(6, "lvl6.png", "k q 9 1 z m a c k j"),
			new LevelDefinition(7, "lvl7.png", "F1 = 5 g ; F3 [ q 0 F8"),
			new LevelDefinition(8, "lvl8.png", "z 1 0 g n r q p 4 v"),
			new LevelDefinition(9, "lvl9.png", "z 1 8 g f q 5 0 1 v"),
			new LevelDefinition(10, "lvl10.jpg", "7 j t z p o 0 2 4 x")));

	final int number;
	final String background;
	final List<Key> keys;

	private LevelDefinition(int number, String background, String keys) {
		this.number = number;
		this.background = background;
		List<Key> list = new ArrayList<>();
		for (String label : keys.trim().split("\\s+")) {
			list.add(new Key(label, keyCodeFor(label)));
		}
		this.keys = Collections.unmodifiableList(list);
	}

	static List<LevelDefinition> all() {
		return LEVELS;
	}

	static LevelDefinition get(int number) {
		return LEVELS.get(number - 1);
	}

	/** Turns a label such as "a", "7", ";" or "F9" into the key code Java reports for that key. */
	static int keyCodeFor(String label) {
		if (label.length() > 1 && label.charAt(0) == 'F') {
			int n = Integer.parseInt(label.substring(1));
			if (n >= 1 && n <= 12) {
				return KeyEvent.VK_F1 + n - 1;
			}
		}
		if (label.length() == 1) {
			char c = label.charAt(0);
			if (c >= 'a' && c <= 'z') {
				return KeyEvent.VK_A + (c - 'a');
			}
			if (c >= '0' && c <= '9') {
				return KeyEvent.VK_0 + (c - '0');
			}
			switch (c) {
			case '/':
				return KeyEvent.VK_SLASH;
			case '=':
				return KeyEvent.VK_EQUALS;
			case '-':
				return KeyEvent.VK_MINUS;
			case ';':
				return KeyEvent.VK_SEMICOLON;
			case '[':
				return KeyEvent.VK_OPEN_BRACKET;
			case ']':
				return KeyEvent.VK_CLOSE_BRACKET;
			case ',':
				return KeyEvent.VK_COMMA;
			case '.':
				return KeyEvent.VK_PERIOD;
			default:
				break;
			}
		}
		throw new IllegalArgumentException("Unsupported key label: " + label);
	}
}
