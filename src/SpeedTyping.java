import javax.swing.SwingUtilities;

/** Starts the game. */
public final class SpeedTyping {

	private SpeedTyping() {
	}

	public static void main(String[] args) {
		GameState state = GameState.load(GameState.defaultSaveFile());
		SwingUtilities.invokeLater(() -> new GameWindow(state).setVisible(true));
	}
}
