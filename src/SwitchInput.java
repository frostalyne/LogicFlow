import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * SwitchInput - a clickable toggle switch with one output pin on its right edge.
 * Clicking flips isOn between true (ON) and false (OFF).
 */
public class SwitchInput extends CircuitComponent {
    public static final int CARD_WIDTH = 96;
    public static final int CARD_HEIGHT = 56;
    private static final Color SIGNAL_COLOR = new Color(0x22D3EE);

    private boolean isOn;

    /** Creates an OFF switch with one output pin, placed at the given cell. */
    public SwitchInput(int row, int col, String label) {
        super(row, col, CARD_WIDTH, CARD_HEIGHT, label);
        this.isOn = false;
        // One output pin on the right edge, centered vertically.
        outputPins.add(new Pin("out", this, true, width, height / 2));
    }

    /** Flips the switch between ON and OFF. */
    public void toggle() {
        isOn = !isOn;
    }

    /** Returns true when the switch is ON. */
    public boolean isOn() {
        return isOn;
    }

    /** Copies the switch state to its output pin. */
    @Override
    public void evaluate() {
        // The switch drives its output pin with its own state.
        outputPins.get(0).setSignalState(isOn);
    }

    /** Paints the switch card, its ON/OFF badge, and its output pin dot. */
    @Override
    public void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Dark rounded card with a bright border when ON.
        g.setColor(new Color(0x262C38));
        g.fillRoundRect(x, y, width, height, 16, 16);
        g.setColor(isOn ? SIGNAL_COLOR : new Color(0x465064));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, width, height, 16, 16);

        // Component label.
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.setColor(new Color(0xE5E7EB));
        drawCenteredString(g, label, x + width / 2, y + 20);

        // ON / OFF badge pill.
        int badgeWidth = 46;
        int badgeHeight = 20;
        int badgeX = x + (width - badgeWidth) / 2;
        int badgeY = y + height - badgeHeight - 8;
        g.setColor(isOn ? SIGNAL_COLOR : new Color(0x3A4254));
        g.fillRoundRect(badgeX, badgeY, badgeWidth, badgeHeight, 10, 10);
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        g.setColor(isOn ? new Color(0x0B1220) : new Color(0x9CA3AF));
        drawCenteredString(g, isOn ? "ON" : "OFF", x + width / 2, badgeY + 14);

        // Output pin dot.
        drawPinDot(g, outputPins.get(0));
    }

    /** Draws text centered horizontally around centerX, with the given baseline. */
    private void drawCenteredString(Graphics2D g, String text, int centerX, int baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }
}
