import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * LedOutput - a light bulb with one input pin on its left edge.
 * The bulb glows bright cyan/yellow when its input signal is true.
 */
public class LedOutput extends CircuitComponent {
    public static final int BOX_WIDTH = 96;
    public static final int BOX_HEIGHT = 100;
    private static final int BULB_CENTER_Y = 44;
    private static final int BULB_RADIUS = 24;

    private boolean isLit;

    /** Creates an unlit LED with one input pin, placed at the given cell. */
    public LedOutput(int row, int col, String label) {
        super(row, col, BOX_WIDTH, BOX_HEIGHT, label);
        this.isLit = false;
        // One input pin on the left edge, lined up with the bulb center.
        inputPins.add(new Pin("in", this, false, 0, BULB_CENTER_Y));
    }

    /** Returns true when the LED is lit. */
    public boolean isLit() {
        return isLit;
    }

    /** Copies the signal on the input pin to the bulb state. */
    @Override
    public void evaluate() {
        // The LED copies the signal on its input pin.
        isLit = inputPins.get(0).getSignalState();
    }

    /** Paints the bulb, its glow when lit, the base, and the label. */
    @Override
    public void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = x + width / 2;
        int cy = y + BULB_CENTER_Y;
        int r = BULB_RADIUS;

        if (isLit) {
            // Wide cyan glow, then a tighter yellow glow.
            g.setColor(new Color(34, 211, 238, 45));
            g.fillOval(cx - r - 16, cy - r - 16, (r + 16) * 2, (r + 16) * 2);
            g.setColor(new Color(253, 224, 71, 85));
            g.fillOval(cx - r - 8, cy - r - 8, (r + 8) * 2, (r + 8) * 2);

            // Cyan rim with a bright yellow core.
            g.setColor(new Color(0x67E8F9));
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            g.setColor(new Color(0xFDE047));
            g.fillOval(cx - r + 4, cy - r + 4, (r - 4) * 2, (r - 4) * 2);

            // Small white highlight.
            g.setColor(new Color(255, 255, 255, 200));
            g.fillOval(cx - 12, cy - 15, 9, 9);
        } else {
            // Bulb is dark when off.
            g.setColor(new Color(0x2A303C));
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            g.setColor(new Color(0x4B5563));
            g.setStroke(new BasicStroke(2f));
            g.drawOval(cx - r, cy - r, r * 2, r * 2);
        }

        // Screw base under the bulb.
        g.setColor(isLit ? new Color(0x9CA3AF) : new Color(0x6B7280));
        g.fillRoundRect(cx - 10, cy + r - 4, 20, 16, 6, 6);
        g.setColor(new Color(0x1E222A));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(cx - 9, cy + r + 2, cx + 9, cy + r + 2);
        g.drawLine(cx - 9, cy + r + 7, cx + 9, cy + r + 7);

        // Component label.
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.setColor(new Color(0x9CA3AF));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, cx - fm.stringWidth(label) / 2, cy + r + 28);

        // Input pin dot.
        drawPinDot(g, inputPins.get(0));
    }
}
