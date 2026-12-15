import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * Wire - connects one output pin (source) to one input pin (target).
 * It carries a single boolean signal and paints itself as a smooth curve.
 */
public class Wire {
    private static final Color SIGNAL_COLOR = new Color(0x22D3EE);
    private static final Color IDLE_COLOR = new Color(0x5B6472);

    private Pin source;
    private Pin target;

    public Wire(Pin source, Pin target) {
        this.source = source;
        this.target = target;
    }

    public Pin getSource() {
        return source;
    }

    public Pin getTarget() {
        return target;
    }

    /** Copies the source pin's signal to the target pin. */
    public void updateSignal() {
        target.setSignalState(source.getSignalState());
    }

    public void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int x1 = source.getWorldX();
        int y1 = source.getWorldY();
        int x2 = target.getWorldX();
        int y2 = target.getWorldY();

        // Horizontal pull on the control points gives a smooth S-curve.
        int curve = Math.max(40, Math.abs(x2 - x1) / 2);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x1, y1);
        path.curveTo(x1 + curve, y1, x2 - curve, y2, x2, y2);

        boolean on = source.getSignalState();
        if (on) {
            // Soft glow under the live wire.
            g.setColor(new Color(34, 211, 238, 55));
            g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(path);
        }

        g.setColor(on ? SIGNAL_COLOR : IDLE_COLOR);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
    }
}
