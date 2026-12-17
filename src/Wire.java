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
    private static final Color SELECTION_GLOW_COLOR = new Color(103, 232, 249, 90);
    private static final Color SELECTION_COLOR = new Color(0xE0F7FF);
    private static final double HIT_TOLERANCE = 8.0;
    private static final int CURVE_STEPS = 48;

    private Pin source;
    private Pin target;

    /** Creates a wire from an output pin to an input pin. */
    public Wire(Pin source, Pin target) {
        this.source = source;
        this.target = target;
    }

    /** Returns the output pin at the start of this wire. */
    public Pin getSource() {
        return source;
    }

    /** Returns the input pin at the end of this wire. */
    public Pin getTarget() {
        return target;
    }

    /** Copies the source pin's signal to the target pin. */
    public void updateSignal() {
        target.setSignalState(source.getSignalState());
    }

    /** Paints the wire in its normal, unselected style. */
    public void draw(Graphics2D g) {
        draw(g, false);
    }

    /** Paints the wire, with a glow and crisp highlight when selected. */
    public void draw(Graphics2D g, boolean selected) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int x1 = source.getWorldX();
        int y1 = source.getWorldY();
        int x2 = target.getWorldX();
        int y2 = target.getWorldY();

        // Horizontal pull on the control points gives a smooth S-curve.
        Path2D.Double path = buildCurve(x1, y1, x2, y2);

        if (selected) {
            // Soft glow behind the selected wire.
            g.setColor(SELECTION_GLOW_COLOR);
            g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(path);
        }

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

        if (selected) {
            // Crisp highlight line on top of the selected wire.
            g.setColor(SELECTION_COLOR);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(path);
        }
    }

    /** Builds the smooth S-curve that connects the source pin to the target pin. */
    private static Path2D.Double buildCurve(int x1, int y1, int x2, int y2) {
        int curve = Math.max(40, Math.abs(x2 - x1) / 2);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x1, y1);
        path.curveTo(x1 + curve, y1, x2 - curve, y2, x2, y2);
        return path;
    }

    /** Returns true when the point is close to this wire's curve. */
    public boolean isNear(int mouseX, int mouseY) {
        int x1 = source.getWorldX();
        int y1 = source.getWorldY();
        int x2 = target.getWorldX();
        int y2 = target.getWorldY();

        int curve = Math.max(40, Math.abs(x2 - x1) / 2);
        double cx1 = x1 + curve;
        double cy1 = y1;
        double cx2 = x2 - curve;
        double cy2 = y2;

        // Sample the curve as short line segments and take the closest one.
        double prevX = x1;
        double prevY = y1;
        for (int i = 1; i <= CURVE_STEPS; i++) {
            double t = (double) i / CURVE_STEPS;
            double mt = 1.0 - t;
            double px = mt * mt * mt * x1 + 3 * mt * mt * t * cx1
                    + 3 * mt * t * t * cx2 + t * t * t * x2;
            double py = mt * mt * mt * y1 + 3 * mt * mt * t * cy1
                    + 3 * mt * t * t * cy2 + t * t * t * y2;
            if (distanceToSegment(mouseX, mouseY, prevX, prevY, px, py) <= HIT_TOLERANCE) {
                return true;
            }
            prevX = px;
            prevY = py;
        }
        return false;
    }

    /** Distance from a point to a line segment. */
    private static double distanceToSegment(double px, double py,
            double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double lenSq = dx * dx + dy * dy;
        double t = 0;
        if (lenSq > 0) {
            t = ((px - ax) * dx + (py - ay) * dy) / lenSq;
            if (t < 0) {
                t = 0;
            } else if (t > 1) {
                t = 1;
            }
        }
        double closestX = ax + t * dx;
        double closestY = ay + t * dy;
        double ex = px - closestX;
        double ey = py - closestY;
        return Math.sqrt(ex * ex + ey * ey);
    }
}
