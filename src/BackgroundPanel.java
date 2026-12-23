import java.awt.Graphics;
import java.awt.Image;
import javax.swing.JPanel;

/** A screen with a picture stretched across it. Children are placed with setBounds. */
class BackgroundPanel extends JPanel {
	private static final long serialVersionUID = 1L;

	private final transient Image image;

	BackgroundPanel(String imageName) {
		super(null);
		image = Assets.icon(imageName).getImage();
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		g.drawImage(image, 0, 0, getWidth(), getHeight(), this);
	}
}
