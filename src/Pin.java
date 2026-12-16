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

    public Pin(String id, CircuitComponent parent, boolean isOutput, int offsetX, int offsetY) {
        this.id = id;
        this.parent = parent;
        this.isOutput = isOutput;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.signalState = false;
    }

    public String getId() {
        return id;
    }

    public CircuitComponent getParent() {
        return parent;
    }

    public boolean isOutput() {
        return isOutput;
    }

    public int getOffsetX() {
        return offsetX;
    }

    public void setOffsetX(int offsetX) {
        this.offsetX = offsetX;
    }

    public int getOffsetY() {
        return offsetY;
    }

    public void setOffsetY(int offsetY) {
        this.offsetY = offsetY;
    }

    public boolean getSignalState() {
        return signalState;
    }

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
