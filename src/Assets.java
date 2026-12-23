import java.awt.Image;
import java.net.URL;
import javax.swing.ImageIcon;

/** Loads pictures from the Launcher_BG folder (which is on the classpath and inside the jar). */
final class Assets {

	private Assets() {
	}

	static ImageIcon icon(String name) {
		URL url = Assets.class.getResource("/" + name);
		if (url == null) {
			throw new IllegalStateException(
					"Picture not found: " + name + ". Make sure the Launcher_BG folder is on the classpath.");
		}
		return new ImageIcon(url);
	}

	static ImageIcon icon(String name, int width, int height) {
		return new ImageIcon(icon(name).getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH));
	}
}
