import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;

/**
 * CircuitComponent - the abstract base class for every part on the board.
 * A component sits on one grid cell, owns its pins, and knows how to
 * simulate itself (evaluate) and paint itself (draw).
 */
public abstract class CircuitComponent {
    protected int row;
    protected int col;
    protected int x;
    protected int y;
    protected int width;
    protected int height;
    protected String label;
    protected ArrayList<Pin> inputPins;
    protected ArrayList<Pin> outputPins;

    /** Creates a component at a grid cell with the given size and label. */
    public CircuitComponent(int row, int col, int width, int height, String label) {
        this.row = row;
        this.col = col;
        this.x = col * CircuitBoard.CELL_SIZE;
        this.y = row * CircuitBoard.CELL_SIZE;
        this.width = width;
        this.height = height;
        this.label = label;
        this.inputPins = new ArrayList<Pin>();
        this.outputPins = new ArrayList<Pin>();
    }

    /** Recomputes this component's outputs from its inputs. */
    public abstract void evaluate();

    /** Paints this component at its current position. */
    public abstract void draw(Graphics2D g);

    /** Moves this component to a grid cell and updates its pixel position. */
    public void setPosition(int row, int col) {
        this.row = row;
        this.col = col;
        this.x = col * CircuitBoard.CELL_SIZE;
        this.y = row * CircuitBoard.CELL_SIZE;
    }

    /** Moves this component's top-left pixel position without changing its cell. */
    public void setPixelPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /** Returns true when the given screen point is inside this component's box. */
    public boolean contains(int mouseX, int mouseY) {
        return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
    }

    /** Draws a small colored dot for a pin (cyan = signal on, gray = off). */
    protected void drawPinDot(Graphics2D g, Pin pin) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int px = pin.getWorldX();
        int py = pin.getWorldY();
        g.setColor(pin.getSignalState() ? new Color(0x22D3EE) : new Color(0x5B6472));
        g.fillOval(px - 5, py - 5, 10, 10);
        g.setColor(new Color(0x11151C));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(px - 5, py - 5, 10, 10);
    }

    /** Draws a pin dot with a cyan glow behind it when its signal is true. */
    protected void drawGlowPin(Graphics2D g, Pin pin) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (pin.getSignalState()) {
            int px = pin.getWorldX();
            int py = pin.getWorldY();
            g.setColor(new Color(34, 211, 238, 55));
            g.fillOval(px - 10, py - 10, 20, 20);
            g.setColor(new Color(34, 211, 238, 110));
            g.fillOval(px - 7, py - 7, 14, 14);
        }
        drawPinDot(g, pin);
    }

    /** Returns the grid row of this component. */
    public int getRow() {
        return row;
    }

    /** Returns the grid column of this component. */
    public int getCol() {
        return col;
    }

    /** Returns the left pixel position of this component. */
    public int getX() {
        return x;
    }

    /** Returns the top pixel position of this component. */
    public int getY() {
        return y;
    }

    /** Returns the pixel width of this component. */
    public int getWidth() {
        return width;
    }

    /** Returns the pixel height of this component. */
    public int getHeight() {
        return height;
    }

    /** Returns the display label of this component. */
    public String getLabel() {
        return label;
    }

    /** Returns the input pins of this component. */
    public ArrayList<Pin> getInputPins() {
        return inputPins;
    }

    /** Returns the output pins of this component. */
    public ArrayList<Pin> getOutputPins() {
        return outputPins;
    }
}
