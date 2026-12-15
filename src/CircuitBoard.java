import java.util.ArrayList;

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

    /** Runs one simulation step: refresh outputs, move signals, refresh results. */
    public void stepSimulation() {
        // 1. Every component refreshes its output pins (e.g. a switch writes isOn).
        for (CircuitComponent c : components) {
            c.evaluate();
        }
        // 2. Every wire copies the new source signal to its target pin.
        for (Wire w : wires) {
            w.updateSignal();
        }
        // 3. Every component reads its inputs again (e.g. an LED turns on).
        for (CircuitComponent c : components) {
            c.evaluate();
        }
    }

    public CircuitComponent[][] getGrid() {
        return grid;
    }

    public CircuitComponent getComponentAt(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return null;
        }
        return grid[row][col];
    }

    public ArrayList<CircuitComponent> getComponents() {
        return components;
    }

    public ArrayList<Wire> getWires() {
        return wires;
    }
}
