import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * XorGate - a two-input XOR gate (exclusive OR).
 * The output pin is true only when the two input pins differ.
 */
public class XorGate extends CircuitComponent {
    public static final int GATE_WIDTH = 96;
    public static final int GATE_HEIGHT = 72;
    private static final Color SIGNAL_COLOR = new Color(0x22D3EE);

    /** Creates an XOR gate with two input pins and one output pin. */
    public XorGate(int row, int col, String label) {
        super(row, col, GATE_WIDTH, GATE_HEIGHT, label);
        // Two input pins on the left edge, one output pin on the right edge.
        inputPins.add(new Pin("in0", this, false, 0, 22));
        inputPins.add(new Pin("in1", this, false, 0, 50));
        outputPins.add(new Pin("out", this, true, GATE_WIDTH, 36));
    }

    /** Sets the output true only when the two inputs differ. */
    @Override
    public void evaluate() {
        boolean in0 = inputPins.get(0).getSignalState();
        boolean in1 = inputPins.get(1).getSignalState();
        outputPins.get(0).setSignalState(in0 != in1);
    }

    /** Paints the gate card, its label, and its pins. */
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

        // Extra line on the left edge marks the XOR shape.
        g.setColor(active ? SIGNAL_COLOR : new Color(0x8A94A6));
        g.drawLine(x + 2, y + 14, x + 2, y + height - 14);

        // Gate name in the center.
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(active ? SIGNAL_COLOR : new Color(0xE5E7EB));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, x + (width - fm.stringWidth(label)) / 2, y + height / 2 + 6);

        // Pins glow cyan when their signal is true.
        for (Pin p : inputPins) {
            drawGlowPin(g, p);
        }
        for (Pin p : outputPins) {
            drawGlowPin(g, p);
        }
    }
}
