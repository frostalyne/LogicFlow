import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * ClockInput - a clock signal source with no input pins and one output pin.
 * Each pulse() call flips its state between HIGH and LOW.
 */
public class ClockInput extends CircuitComponent {
    public static final int CARD_WIDTH = 96;
    public static final int CARD_HEIGHT = 64;
    private static final Color SIGNAL_COLOR = new Color(0x22D3EE);

    private boolean isHigh;

    /** Creates a LOW clock with one output pin, placed at the given cell. */
    public ClockInput(int row, int col, String label) {
        super(row, col, CARD_WIDTH, CARD_HEIGHT, label);
        this.isHigh = false;
        // One output pin on the right edge, centered vertically.
        outputPins.add(new Pin("out", this, true, width, height / 2));
    }

    /** Flips the clock between HIGH and LOW and updates its output pin. */
    public void pulse() {
        isHigh = !isHigh;
        evaluate();
    }

    /** Returns true when the clock is HIGH. */
    public boolean isHigh() {
        return isHigh;
    }

    /** Copies the clock state to its output pin. */
    @Override
    public void evaluate() {
        // The clock drives its output pin with its own state.
        outputPins.get(0).setSignalState(isHigh);
    }

    /** Paints the clock card, its square-wave icon, and its output pin. */
    @Override
    public void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Dark rounded card with a bright border when HIGH.
        g.setColor(new Color(0x262C38));
        g.fillRoundRect(x, y, width, height, 16, 16);
        g.setColor(isHigh ? SIGNAL_COLOR : new Color(0x465064));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, width, height, 16, 16);

        // Component label.
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.setColor(new Color(0xE5E7EB));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, x + (width - fm.stringWidth(label)) / 2, y + 20);

        // Square-wave icon across the middle of the card.
        int wx = x + 24;
        int ww = width - 48;
        int cy = y + 40;
        int hi = cy - 8;
        int lo = cy + 8;
        Path2D.Double wave = new Path2D.Double();
        wave.moveTo(wx, lo);
        wave.lineTo(wx + ww * 0.20, lo);
        wave.lineTo(wx + ww * 0.20, hi);
        wave.lineTo(wx + ww * 0.45, hi);
        wave.lineTo(wx + ww * 0.45, lo);
        wave.lineTo(wx + ww * 0.70, lo);
        wave.lineTo(wx + ww * 0.70, hi);
        wave.lineTo(wx + ww, hi);
        g.setColor(isHigh ? SIGNAL_COLOR : new Color(0x9CA3AF));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(wave);

        // Output pin dot with a glow when its signal is true.
        drawGlowPin(g, outputPins.get(0));
    }
}
