import java.awt.event.KeyEvent;

/** A screen shown inside the game window. */
interface GameScreen {

	/** Called for every key press while this screen is showing. Return true if the key was used. */
	boolean keyPressed(KeyEvent e);

	/** Called for every character typed while this screen is showing. Return true if it was used. */
	default boolean keyTyped(char c) {
		return false;
	}

	/** Called each time the screen is shown, so it can refresh what it displays. */
	default void onShow() {
	}
}
