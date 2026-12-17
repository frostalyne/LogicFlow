import java.util.ArrayList;
import java.util.HashSet;

/**
 * CircuitBoard - the simulation model for the whole circuit.
 * It stores the placement grid, every component, and every wire.
 */
public class CircuitBoard {
    public static final int ROWS = 20;
    public static final int COLS = 30;
    public static final int CELL_SIZE = 24;

    private CircuitComponent[][] grid;
    private ArrayList<CircuitComponent> components;
    private ArrayList<Wire> wires;

    /** Creates an empty board with an all-null grid and no wires. */
    public CircuitBoard() {
        grid = new CircuitComponent[ROWS][COLS];
        components = new ArrayList<CircuitComponent>();
        wires = new ArrayList<Wire>();
    }

    /** Adds a component to the board and records it in its grid cell. */
    public void addComponent(CircuitComponent c) {
        components.add(c);
        if (c.getRow() >= 0 && c.getRow() < ROWS && c.getCol() >= 0 && c.getCol() < COLS) {
            grid[c.getRow()][c.getCol()] = c;
        }
    }

    /** Adds a wire between two pins. */
    public void addWire(Wire w) {
        wires.add(w);
    }

    /**
     * Removes a component from the board. Every wire connected to any of its
     * pins is removed too, and each removed wire resets its target pin to
     * false. Then the simulation runs again.
     */
    public void deleteComponent(CircuitComponent c) {
        if (c == null) {
            return;
        }
        ArrayList<Wire> connected = new ArrayList<Wire>();
        for (Wire w : wires) {
            if (w.getSource().getParent() == c || w.getTarget().getParent() == c) {
                connected.add(w);
            }
        }
        for (Wire w : connected) {
            w.getTarget().setSignalState(false);
            wires.remove(w);
        }
        for (Pin p : c.getInputPins()) {
            p.setSignalState(false);
        }
        for (Pin p : c.getOutputPins()) {
            p.setSignalState(false);
        }
        removeFromGrid(c);
        components.remove(c);
        stepSimulation();
    }

    /** Removes a wire, resets its target pin to false, and runs the simulation. */
    public void deleteWire(Wire w) {
        if (w == null || !wires.remove(w)) {
            return;
        }
        w.getTarget().setSignalState(false);
        stepSimulation();
    }

    /** Removes every component, wire, and grid entry from the board. */
    public void clearBoard() {
        components.clear();
        wires.clear();
        for (int r = 0; r < ROWS; r++) {
            for (int k = 0; k < COLS; k++) {
                grid[r][k] = null;
            }
        }
    }

    /**
     * Rebuilds the 2D grid from scratch so every component sits in the cell
     * that matches its current row and column.
     */
    public void rebuildGrid() {
        for (int r = 0; r < ROWS; r++) {
            for (int k = 0; k < COLS; k++) {
                grid[r][k] = null;
            }
        }
        for (CircuitComponent c : components) {
            int row = c.getRow();
            int col = c.getCol();
            if (row >= 0 && row < ROWS && col >= 0 && col < COLS) {
                grid[row][col] = c;
            }
        }
    }

    /** Returns true when the given input pin already has an incoming wire. */
    public boolean hasIncomingWire(Pin targetPin) {
        for (Wire w : wires) {
            if (w.getTarget() == targetPin) {
                return true;
            }
        }
        return false;
    }

    /**
     * Connects an output pin to a free input pin on a different component,
     * adds the wire, and runs the simulation. Returns the new wire, or null
     * when the connection is not allowed.
     */
    public Wire connectPins(Pin source, Pin target) {
        if (source == null || target == null) {
            return null;
        }
        if (!source.isOutput() || target.isOutput()) {
            return null;
        }
        if (source.getParent() == target.getParent()) {
            return null;
        }
        if (hasIncomingWire(target)) {
            return null;
        }
        Wire w = new Wire(source, target);
        wires.add(w);
        stepSimulation();
        return w;
    }

    /**
     * Runs one simulation step: refreshes every component and propagates
     * signals downstream along wires. A fresh visited set per starting
     * component stops infinite loops when wires form a feedback cycle.
     */
    public void stepSimulation() {
        for (CircuitComponent c : components) {
            propagateFrom(c, new HashSet<CircuitComponent>());
        }
    }

    /**
     * Evaluates the current component, copies its output signals to the
     * connected wires, and recurses into the target components. The visited
     * set stops the walk when it reaches a component it already saw.
     */
    private void propagateFrom(CircuitComponent current, HashSet<CircuitComponent> visited) {
        if (current == null || visited.contains(current)) {
            return;
        }
        visited.add(current);
        current.evaluate();
        for (Wire w : wires) {
            if (w.getSource().getParent() != current) {
                continue;
            }
            w.updateSignal();
            propagateFrom(w.getTarget().getParent(), visited);
        }
    }

    /**
     * Finds the first grid cell, scanning row by row, where a box of the given
     * pixel size fits without touching an existing component.
     * Returns {row, col}, or null when the board is full.
     */
    public int[] findOpenCell(int width, int height) {
        int margin = 12;
        for (int row = 1; row < ROWS; row++) {
            for (int col = 1; col < COLS; col++) {
                int px = col * CELL_SIZE;
                int py = row * CELL_SIZE;
                if (px + width + margin > COLS * CELL_SIZE) {
                    continue;
                }
                if (py + height + margin > ROWS * CELL_SIZE) {
                    continue;
                }
                if (!overlapsAny(px - margin, py - margin, width + margin * 2, height + margin * 2)) {
                    return new int[] { row, col };
                }
            }
        }
        return null;
    }

    /** Returns true when the given pixel rectangle touches any existing component. */
    private boolean overlapsAny(int px, int py, int width, int height) {
        return overlapsAny(px, py, width, height, null);
    }

    /**
     * Returns true when the given pixel rectangle touches any existing
     * component other than the ignored one.
     */
    private boolean overlapsAny(int px, int py, int width, int height, CircuitComponent ignore) {
        for (CircuitComponent c : components) {
            if (c == ignore) {
                continue;
            }
            boolean overlapX = px < c.getX() + c.getWidth() && px + width > c.getX();
            boolean overlapY = py < c.getY() + c.getHeight() && py + height > c.getY();
            if (overlapX && overlapY) {
                return true;
            }
        }
        return false;
    }

    /** Returns true when a component of the given size fits on this cell. */
    public boolean isCellOpen(int row, int col, int width, int height, CircuitComponent ignore) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return false;
        }
        int px = col * CELL_SIZE;
        int py = row * CELL_SIZE;
        if (px + width > COLS * CELL_SIZE || py + height > ROWS * CELL_SIZE) {
            return false;
        }
        return !overlapsAny(px, py, width, height, ignore);
    }

    /** Clears every grid cell that points at the given component. */
    public void removeFromGrid(CircuitComponent c) {
        for (int r = 0; r < ROWS; r++) {
            for (int k = 0; k < COLS; k++) {
                if (grid[r][k] == c) {
                    grid[r][k] = null;
                }
            }
        }
    }

    /**
     * Moves a component to a grid cell and records it there.
     * Wires follow automatically because every pin reads its parent position.
     * Returns false when the cell is busy or out of bounds.
     */
    public boolean moveComponent(CircuitComponent c, int row, int col) {
        if (c == null || !isCellOpen(row, col, c.getWidth(), c.getHeight(), c)) {
            return false;
        }
        removeFromGrid(c);
        c.setPosition(row, col);
        grid[row][col] = c;
        return true;
    }

    /**
     * Finds the open cell closest to a dropped pixel position, ignoring the
     * dropped component itself. Returns {row, col}, or null when none fits.
     */
    public int[] findSnapCell(CircuitComponent c, int px, int py) {
        if (c == null) {
            return null;
        }
        int desiredRow = clamp(Math.round((float) py / CELL_SIZE), 0, ROWS - 1);
        int desiredCol = clamp(Math.round((float) px / CELL_SIZE), 0, COLS - 1);
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int r = 0; r < ROWS; r++) {
            for (int k = 0; k < COLS; k++) {
                if (!isCellOpen(r, k, c.getWidth(), c.getHeight(), c)) {
                    continue;
                }
                int dr = r - desiredRow;
                int dc = k - desiredCol;
                int dist = dr * dr + dc * dc;
                if (dist < bestDist) {
                    bestDist = dist;
                    best = new int[] { r, k };
                }
            }
        }
        return best;
    }

    /**
     * Snaps a component to the open cell nearest its dropped pixel position.
     * Returns false when no open cell exists.
     */
    public boolean snapComponent(CircuitComponent c, int px, int py) {
        int[] cell = findSnapCell(c, px, py);
        if (cell == null) {
            return false;
        }
        return moveComponent(c, cell[0], cell[1]);
    }

    private int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    /** Returns the 2D placement grid of the board. */
    public CircuitComponent[][] getGrid() {
        return grid;
    }

    /** Returns the component in the given cell, or null when empty or out of bounds. */
    public CircuitComponent getComponentAt(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return null;
        }
        return grid[row][col];
    }

    /** Returns all components on the board. */
    public ArrayList<CircuitComponent> getComponents() {
        return components;
    }

    /** Returns all wires on the board. */
    public ArrayList<Wire> getWires() {
        return wires;
    }
}
