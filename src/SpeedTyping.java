import javax.swing.SwingUtilities;

/** Starts the game. */
public final class SpeedTyping {

	private SpeedTyping() {
	}

	public static void main(String[] args) {
		GameState state = new GameState();
		state.loadSettings(GameState.defaultSettingsFile());
		SwingUtilities.invokeLater(() -> new GameWindow(state).setVisible(true));
	}
}
