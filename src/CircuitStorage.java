import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * CircuitStorage - saves and loads a CircuitBoard as a pretty-printed JSON file
 * with Gson, and builds the built-in circuit presets.
 * Components store their type name, grid position, label, and ON/HIGH state.
 * Wires store component and pin indexes so connections rebuild on load.
 */
public class CircuitStorage {
    public static final String PRESET_HALF_ADDER = "Half Adder";
    public static final String PRESET_CLOCK_XOR = "Clock XOR Demo";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** JSON root object for one saved circuit. */
    private static class BoardData {
        int version = 1;
        List<ComponentData> components = new ArrayList<ComponentData>();
        List<WireData> wires = new ArrayList<WireData>();
    }

    /** JSON entry for one component. */
    private static class ComponentData {
        String type;
        int row;
        int col;
        String label;
        boolean state;
    }

    /** JSON entry for one wire, using indexes into the component and pin lists. */
    private static class WireData {
        int sourceComponent;
        int sourcePin;
        int targetComponent;
        int targetPin;
    }

    /**
     * Saves the board to the given file as pretty-printed JSON.
     * Throws IOException when the file cannot be written.
     */
    public static void saveToJson(CircuitBoard board, File file) throws IOException {
        if (board == null) {
            throw new IOException("No board to save.");
        }
        if (file == null) {
            throw new IOException("No file selected.");
        }
        BoardData data = buildData(board);
        Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
        try {
            GSON.toJson(data, writer);
            writer.flush();
        } finally {
            writer.close();
        }
    }

    /**
     * Loads a circuit from the given JSON file into the board. Clears the old
     * board, rebuilds components and wires, updates the grid, and runs the
     * simulation. Throws IOException for missing files, bad JSON, or invalid
     * data, and leaves the old board untouched in those cases.
     */
    public static void loadFromJson(File file, CircuitBoard board) throws IOException {
        if (file == null) {
            throw new IOException("No file selected.");
        }
        if (!file.exists() || !file.isFile()) {
            throw new IOException("File not found: " + file.getPath());
        }
        BoardData data;
        Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
        try {
            data = GSON.fromJson(reader, BoardData.class);
        } catch (JsonParseException e) {
            throw new IOException("Invalid JSON file: " + e.getMessage(), e);
        } finally {
            reader.close();
        }
        applyData(board, data);
    }

    /** Clears the board and loads one of the built-in presets. */
    public static void loadPreset(CircuitBoard board, String presetName) throws IOException {
        if (presetName == null) {
            throw new IOException("No preset selected.");
        }
        BoardData data;
        if (PRESET_HALF_ADDER.equals(presetName)) {
            data = buildHalfAdder();
        } else if (PRESET_CLOCK_XOR.equals(presetName)) {
            data = buildClockXorDemo();
        } else {
            throw new IOException("Unknown preset: " + presetName);
        }
        applyData(board, data);
    }

    /** Returns the names of all built-in presets. */
    public static String[] getPresetNames() {
        return new String[] { PRESET_HALF_ADDER, PRESET_CLOCK_XOR };
    }

    /** Builds the JSON data for the current board. */
    private static BoardData buildData(CircuitBoard board) throws IOException {
        BoardData data = new BoardData();
        ArrayList<CircuitComponent> components = board.getComponents();
        for (CircuitComponent c : components) {
            ComponentData cd = new ComponentData();
            cd.type = c.getClass().getSimpleName();
            cd.row = c.getRow();
            cd.col = c.getCol();
            cd.label = c.getLabel();
            if (c instanceof SwitchInput) {
                cd.state = ((SwitchInput) c).isOn();
            } else if (c instanceof ClockInput) {
                cd.state = ((ClockInput) c).isHigh();
            } else {
                cd.state = false;
            }
            data.components.add(cd);
        }
        for (Wire w : board.getWires()) {
            int sourceComponent = components.indexOf(w.getSource().getParent());
            int targetComponent = components.indexOf(w.getTarget().getParent());
            if (sourceComponent < 0 || targetComponent < 0) {
                throw new IOException("A wire refers to a component that is not on the board.");
            }
            WireData wd = new WireData();
            wd.sourceComponent = sourceComponent;
            wd.sourcePin = w.getSource().getParent().getOutputPins().indexOf(w.getSource());
            wd.targetComponent = targetComponent;
            wd.targetPin = w.getTarget().getParent().getInputPins().indexOf(w.getTarget());
            if (wd.sourcePin < 0 || wd.targetPin < 0) {
                throw new IOException("A wire refers to a pin that does not exist.");
            }
            data.wires.add(wd);
        }
        return data;
    }

    /** Builds every component and wire, then swaps them onto the board. */
    private static void applyData(CircuitBoard board, BoardData data) throws IOException {
        if (board == null) {
            throw new IOException("No board to load into.");
        }
        if (data == null) {
            throw new IOException("Circuit JSON is empty.");
        }
        List<ComponentData> componentData = data.components != null
                ? data.components : new ArrayList<ComponentData>();
        List<WireData> wireData = data.wires != null
                ? data.wires : new ArrayList<WireData>();

        // Build everything first, so a bad entry leaves the old board intact.
        ArrayList<CircuitComponent> built = new ArrayList<CircuitComponent>();
        for (ComponentData cd : componentData) {
            if (cd == null) {
                throw new IOException("Invalid component entry.");
            }
            built.add(createComponent(cd));
        }

        // Validate every wire index before the old board is cleared.
        ArrayList<Wire> builtWires = new ArrayList<Wire>();
        for (WireData wd : wireData) {
            if (wd == null) {
                throw new IOException("Invalid wire entry.");
            }
            if (wd.sourceComponent < 0 || wd.sourceComponent >= built.size()
                    || wd.targetComponent < 0 || wd.targetComponent >= built.size()) {
                throw new IOException("A wire refers to a missing component.");
            }
            CircuitComponent sourceParent = built.get(wd.sourceComponent);
            CircuitComponent targetParent = built.get(wd.targetComponent);
            if (wd.sourcePin < 0 || wd.sourcePin >= sourceParent.getOutputPins().size()) {
                throw new IOException("A wire refers to a missing output pin.");
            }
            if (wd.targetPin < 0 || wd.targetPin >= targetParent.getInputPins().size()) {
                throw new IOException("A wire refers to a missing input pin.");
            }
            builtWires.add(new Wire(
                    sourceParent.getOutputPins().get(wd.sourcePin),
                    targetParent.getInputPins().get(wd.targetPin)));
        }

        board.clearBoard();
        for (CircuitComponent c : built) {
            board.addComponent(c);
        }
        for (Wire w : builtWires) {
            board.addWire(w);
        }
        board.rebuildGrid();
        board.stepSimulation();
    }

    /** Creates one component from its saved data. */
    private static CircuitComponent createComponent(ComponentData cd) throws IOException {
        if (cd.type == null) {
            throw new IOException("Component has no type.");
        }
        if (cd.row < 0 || cd.row >= CircuitBoard.ROWS
                || cd.col < 0 || cd.col >= CircuitBoard.COLS) {
            throw new IOException("Component " + cd.type + " is outside the board.");
        }
        String label = cd.label != null ? cd.label : cd.type;
        CircuitComponent c;
        if (cd.type.equals("SwitchInput")) {
            SwitchInput sw = new SwitchInput(cd.row, cd.col, label);
            if (cd.state != sw.isOn()) {
                sw.toggle();
            }
            c = sw;
        } else if (cd.type.equals("ClockInput")) {
            ClockInput clock = new ClockInput(cd.row, cd.col, label);
            if (cd.state != clock.isHigh()) {
                clock.pulse();
            }
            c = clock;
        } else if (cd.type.equals("AndGate")) {
            c = new AndGate(cd.row, cd.col, label);
        } else if (cd.type.equals("OrGate")) {
            c = new OrGate(cd.row, cd.col, label);
        } else if (cd.type.equals("NotGate")) {
            c = new NotGate(cd.row, cd.col, label);
        } else if (cd.type.equals("XorGate")) {
            c = new XorGate(cd.row, cd.col, label);
        } else if (cd.type.equals("LedOutput")) {
            c = new LedOutput(cd.row, cd.col, label);
        } else {
            throw new IOException("Unknown component type: " + cd.type);
        }
        return c;
    }

    /** Half adder: two switches feed one XOR (SUM) and one AND (CARRY). */
    private static BoardData buildHalfAdder() {
        BoardData data = new BoardData();
        addComp(data, "SwitchInput", 3, 2, "A", true);
        addComp(data, "SwitchInput", 7, 2, "B", false);
        addComp(data, "XorGate", 3, 9, "XOR", false);
        addComp(data, "AndGate", 7, 9, "AND", false);
        addComp(data, "LedOutput", 3, 16, "SUM", false);
        addComp(data, "LedOutput", 7, 16, "CARRY", false);
        addWire(data, 0, 0, 2, 0);
        addWire(data, 1, 0, 2, 1);
        addWire(data, 0, 0, 3, 0);
        addWire(data, 1, 0, 3, 1);
        addWire(data, 2, 0, 4, 0);
        addWire(data, 3, 0, 5, 0);
        return data;
    }

    /** Clock XOR demo: a clock and a switch feed one XOR gate and one LED. */
    private static BoardData buildClockXorDemo() {
        BoardData data = new BoardData();
        addComp(data, "ClockInput", 4, 2, "CLOCK", false);
        addComp(data, "SwitchInput", 8, 2, "Switch", true);
        addComp(data, "XorGate", 5, 9, "XOR", false);
        addComp(data, "LedOutput", 4, 16, "LED", false);
        addWire(data, 0, 0, 2, 0);
        addWire(data, 1, 0, 2, 1);
        addWire(data, 2, 0, 3, 0);
        return data;
    }

    private static void addComp(BoardData data, String type, int row, int col,
            String label, boolean state) {
        ComponentData cd = new ComponentData();
        cd.type = type;
        cd.row = row;
        cd.col = col;
        cd.label = label;
        cd.state = state;
        data.components.add(cd);
    }

    private static void addWire(BoardData data, int sourceComponent, int sourcePin,
            int targetComponent, int targetPin) {
        WireData wd = new WireData();
        wd.sourceComponent = sourceComponent;
        wd.sourcePin = sourcePin;
        wd.targetComponent = targetComponent;
        wd.targetPin = targetPin;
        data.wires.add(wd);
    }
}
