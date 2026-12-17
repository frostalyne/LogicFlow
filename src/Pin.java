/**
 * Pin - a single connection point on a component.
 * Stores its position relative to the parent component and its boolean signal.
 */
public class Pin {
    public static final int PIN_HIT_RADIUS = 12;

    private String id;
    private CircuitComponent parent;
    private boolean isOutput;
    private int offsetX;
    private int offsetY;
    private boolean signalState;

    /** Creates a pin on a parent component at a local offset; output pins drive signals. */
    public Pin(String id, CircuitComponent parent, boolean isOutput, int offsetX, int offsetY) {
        this.id = id;
        this.parent = parent;
        this.isOutput = isOutput;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.signalState = false;
    }

    /** Returns the pin identifier, such as "in0" or "out". */
    public String getId() {
        return id;
    }

    /** Returns the component that owns this pin. */
    public CircuitComponent getParent() {
        return parent;
    }

    /** Returns true when this pin is an output pin. */
    public boolean isOutput() {
        return isOutput;
    }

    /** Returns the horizontal offset from the parent's left edge. */
    public int getOffsetX() {
        return offsetX;
    }

    /** Sets the horizontal offset from the parent's left edge. */
    public void setOffsetX(int offsetX) {
        this.offsetX = offsetX;
    }

    /** Returns the vertical offset from the parent's top edge. */
    public int getOffsetY() {
        return offsetY;
    }

    /** Sets the vertical offset from the parent's top edge. */
    public void setOffsetY(int offsetY) {
        this.offsetY = offsetY;
    }

    /** Returns the current boolean signal on this pin. */
    public boolean getSignalState() {
        return signalState;
    }

    /** Sets the boolean signal on this pin. */
    public void setSignalState(boolean signalState) {
        this.signalState = signalState;
    }

    /** X position of this pin on the board (parent position + local offset). */
    public int getWorldX() {
        return parent.getX() + offsetX;
    }

    /** Y position of this pin on the board (parent position + local offset). */
    public int getWorldY() {
        return parent.getY() + offsetY;
    }

    /** Returns true when the given point is within the pin's clickable radius. */
    public boolean contains(int mouseX, int mouseY) {
        int dx = mouseX - getWorldX();
        int dy = mouseY - getWorldY();
        return dx * dx + dy * dy <= PIN_HIT_RADIUS * PIN_HIT_RADIUS;
    }
}
