import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Small helpers so every screen styles its buttons and labels the same way. */
final class Ui {

	private Ui() {
	}

	static Font font(int style, int size) {
		return new Font("Arial", style, size);
	}

	/** A see-through button with coloured text, like the original game's buttons. */
	static JButton button(String text, Color color, int fontSize, ActionListener action) {
		JButton button = new JButton(text);
		button.setFont(font(Font.BOLD, fontSize));
		button.setForeground(color);
		button.setOpaque(false);
		button.setContentAreaFilled(false);
		button.setFocusPainted(false);
		// Keys are handled by GameWindow for the whole window, so buttons never need keyboard focus.
		button.setFocusable(false);
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		button.addActionListener(action);
		return button;
	}

	static JLabel label(String text, Color color, Font font) {
		JLabel label = new JLabel(text);
		label.setForeground(color);
		label.setFont(font);
		return label;
	}

	static JLabel centeredLabel(String text, Color color, Font font) {
		JLabel label = label(text, color, font);
		label.setHorizontalAlignment(SwingConstants.CENTER);
		return label;
	}

	/** Wraps text so a JLabel breaks it into lines. */
	static String wrap(String text, int widthPx) {
		return "<html><div style='width:" + widthPx + "px'>" + text + "</div></html>";
	}
}
