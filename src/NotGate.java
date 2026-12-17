import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * NotGate - a one-input NOT gate (inverter).
 * The output pin is true only when the input pin is false.
 */
public class NotGate extends CircuitComponent {
    public static final int GATE_WIDTH = 96;
    public static final int GATE_HEIGHT = 72;
    private static final Color SIGNAL_COLOR = new Color(0x22D3EE);
    private static final int BUBBLE_RADIUS = 8;

    /** Creates a NOT gate with one input pin and one output pin. */
    public NotGate(int row, int col, String label) {
        super(row, col, GATE_WIDTH, GATE_HEIGHT, label);
        // One input pin on the left edge, one output pin on the right edge.
        inputPins.add(new Pin("in0", this, false, 0, 36));
        outputPins.add(new Pin("out", this, true, GATE_WIDTH, 36));
    }

    /** Sets the output to the opposite of the input. */
    @Override
    public void evaluate() {
        boolean in0 = inputPins.get(0).getSignalState();
        outputPins.get(0).setSignalState(!in0);
    }

    /** Paints the gate card, the inverter bubble, its label, and its pins. */
    @Override
    public void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        boolean active = outputPins.get(0).getSignalState();

        // Dark gate card; the border glows cyan when the output is active.
        g.setColor(new Color(0x262C38));
        g.fillRoundRect(x, y, width, height, 14, 14);
        g.setColor(active ? SIGNAL_COLOR : new Color(0x465064));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, width, height, 14, 14);

        // Small inverter bubble on the output side of the card.
        int bx = x + width - 16 - BUBBLE_RADIUS;
        int by = y + height / 2 - BUBBLE_RADIUS;
        g.setColor(new Color(0x1A1F28));
        g.fillOval(bx, by, BUBBLE_RADIUS * 2, BUBBLE_RADIUS * 2);
        g.setColor(active ? SIGNAL_COLOR : new Color(0x8A94A6));
        g.drawOval(bx, by, BUBBLE_RADIUS * 2, BUBBLE_RADIUS * 2);

        // Gate name in the center, shifted left to make room for the bubble.
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(active ? SIGNAL_COLOR : new Color(0xE5E7EB));
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (width - 20 - fm.stringWidth(label)) / 2;
        g.drawString(label, textX, y + height / 2 + 6);

        // Pins glow cyan when their signal is true.
        for (Pin p : inputPins) {
            drawGlowPin(g, p);
        }
        for (Pin p : outputPins) {
            drawGlowPin(g, p);
        }
    }
}
