import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Main - starts the LogicFlow desktop window.
 * Builds a demo circuit (one Switch wired to one LED) and a dark toolbar
 * that spawns new Switch, LED, AND, OR, NOT, XOR, and Clock components on
 * open grid cells. Play/Pause runs a 600ms clock timer; Step runs one tick.
 * Save and Load use pretty-printed JSON files, and Presets loads a built-in
 * Half Adder or Clock XOR Demo circuit. A slim bottom bar shows the quick
 * controls.
 */
public class Main {
    private static final Color TOOLBAR_BG = new Color(0x161A21);
    private static final Color BUTTON_BG = new Color(0x2A303C);
    private static final Color BUTTON_FG = new Color(0xE5E7EB);
    private static final Color MUTED_FG = new Color(0x9CA3AF);

    private static final int TICK_MS = 600;

    private static CircuitBoard board;
    private static CircuitPanel panel;
    private static Timer simTimer;
    private static JButton playPauseButton;

    /** Starts the LogicFlow window on the Swing event thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                createWindow();
            }
        });
    }

    private static void createWindow() {
        board = new CircuitBoard();

        // Demo circuit: a switch on the left, an LED on the right.
        SwitchInput switchInput = new SwitchInput(8, 4, "Switch");
        LedOutput led = new LedOutput(7, 18, "LED");
        board.addComponent(switchInput);
        board.addComponent(led);
        board.addWire(new Wire(switchInput.getOutputPins().get(0), led.getInputPins().get(0)));
        board.stepSimulation();

        panel = new CircuitPanel(board);
        bindSpaceKey();

        JFrame frame = new JFrame("LogicFlow");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1220, 720);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.add(createToolbar(), BorderLayout.NORTH);
        frame.add(panel, BorderLayout.CENTER);
        frame.add(createStatusBar(), BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    /** Builds the slim dark bottom bar with quick control hints. */
    private static JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(TOOLBAR_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x2E3642)),
                BorderFactory.createEmptyBorder(5, 14, 5, 14)));

        JLabel hint = new JLabel(
                "Drag from output pin to wire | Click + Del or Right-click to delete | Space/Play to run clock");
        hint.setForeground(MUTED_FG);
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        bar.add(hint, BorderLayout.WEST);
        return bar;
    }

    /** Binds the Space key to Play/Pause while the window has focus. */
    private static void bindSpaceKey() {
        InputMap inputMap = panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = panel.getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "togglePlay");
        actionMap.put("togglePlay", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePlayPause();
            }
        });
    }

    /** Starts or stops the clock timer and updates the Play/Pause label. */
    private static void togglePlayPause() {
        if (simTimer == null || playPauseButton == null) {
            return;
        }
        if (simTimer.isRunning()) {
            simTimer.stop();
            playPauseButton.setText("Play");
        } else {
            simTimer.start();
            playPauseButton.setText("Pause");
        }
    }

    /** Builds the dark top toolbar: spawn buttons on the left, Clear on the right. */
    private static JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(TOOLBAR_BG);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x2E3642)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        left.setBackground(TOOLBAR_BG);

        JLabel title = new JLabel("Add component:");
        title.setForeground(MUTED_FG);
        title.setFont(new Font("SansSerif", Font.BOLD, 12));
        left.add(title);

        left.add(createSpawnButton("Switch", "switch"));
        left.add(createSpawnButton("LED", "led"));
        left.add(createSpawnButton("AND", "and"));
        left.add(createSpawnButton("OR", "or"));
        left.add(createSpawnButton("+ NOT", "not"));
        left.add(createSpawnButton("+ XOR", "xor"));
        left.add(createSpawnButton("+ Clock", "clock"));

        // One shared 600ms timer drives Play/Pause; Step uses the same tick.
        simTimer = new Timer(TICK_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (panel != null) {
                    panel.runSimulationTick();
                }
            }
        });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        right.setBackground(TOOLBAR_BG);
        right.add(createPlayPauseButton());
        right.add(createStepButton());
        right.add(createPresetSelector());
        right.add(createSaveButton());
        right.add(createLoadButton());
        right.add(createClearButton());

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        return toolbar;
    }

    /** Creates one dark toolbar button that spawns the given component type. */
    private static JButton createSpawnButton(String text, final String type) {
        JButton button = styleButton(new JButton(text));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                spawn(type);
            }
        });
        return button;
    }

    /** Creates the Play/Pause toggle button for the 600ms clock timer. */
    private static JButton createPlayPauseButton() {
        playPauseButton = styleButton(new JButton("Play"));
        playPauseButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePlayPause();
            }
        });
        return playPauseButton;
    }

    /** Creates the Step button that runs one manual simulation tick. */
    private static JButton createStepButton() {
        JButton button = styleButton(new JButton("Step"));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panel.runSimulationTick();
            }
        });
        return button;
    }

    /** Creates the Presets dropdown with the built-in circuits. */
    private static JComboBox<String> createPresetSelector() {
        final String[] names = CircuitStorage.getPresetNames();
        final String[] items = new String[names.length + 1];
        items[0] = "Presets";
        for (int i = 0; i < names.length; i++) {
            items[i + 1] = names[i];
        }
        final JComboBox<String> combo = new JComboBox<String>(items);
        combo.setBackground(BUTTON_BG);
        combo.setForeground(BUTTON_FG);
        combo.setFont(new Font("SansSerif", Font.BOLD, 13));
        combo.setFocusable(false);
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3A4254)),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        combo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int idx = combo.getSelectedIndex();
                if (idx <= 0) {
                    return;
                }
                String presetName = (String) combo.getSelectedItem();
                // Reset to the placeholder before loading, so the dropdown
                // can pick the same preset again later.
                combo.setSelectedIndex(0);
                loadPreset(presetName);
            }
        });
        return combo;
    }

    /** Loads a built-in preset onto the board and clears the selection. */
    private static void loadPreset(String presetName) {
        try {
            CircuitStorage.loadPreset(board, presetName);
            panel.clearSelection();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(panel,
                    "Could not load preset: " + ex.getMessage(),
                    "Preset Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Creates the Save button that writes the board to a .json file. */
    private static JButton createSaveButton() {
        JButton button = styleButton(new JButton("Save"));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveCircuit();
            }
        });
        return button;
    }

    /** Creates the Load button that reads a circuit from a .json file. */
    private static JButton createLoadButton() {
        JButton button = styleButton(new JButton("Load"));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadCircuit();
            }
        });
        return button;
    }

    /** Opens a save dialog and writes the board to the chosen .json file. */
    private static void saveCircuit() {
        JFileChooser chooser = createJsonChooser();
        chooser.setDialogTitle("Save Circuit");
        chooser.setSelectedFile(new File("circuit.json"));
        if (chooser.showSaveDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".json")) {
            file = new File(file.getParentFile(), file.getName() + ".json");
        }
        try {
            CircuitStorage.saveToJson(board, file);
            JOptionPane.showMessageDialog(panel,
                    "Circuit saved to " + file.getName() + ".",
                    "Save", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(panel,
                    "Could not save circuit: " + ex.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Opens an open dialog and loads the chosen .json file onto the board. */
    private static void loadCircuit() {
        JFileChooser chooser = createJsonChooser();
        chooser.setDialogTitle("Load Circuit");
        if (chooser.showOpenDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            CircuitStorage.loadFromJson(file, board);
            panel.clearSelection();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(panel,
                    "Could not load circuit: " + ex.getMessage(),
                    "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Creates a file chooser that shows only .json files. */
    private static JFileChooser createJsonChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("JSON files (*.json)", "json"));
        return chooser;
    }

    /** Creates the toolbar button that clears every component and wire. */
    private static JButton createClearButton() {
        JButton button = styleButton(new JButton("Clear"));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                board.clearBoard();
                panel.clearSelection();
            }
        });
        return button;
    }

    /** Applies the dark toolbar button style. */
    private static JButton styleButton(JButton button) {
        button.setBackground(BUTTON_BG);
        button.setForeground(BUTTON_FG);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3A4254)),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        return button;
    }

    /** Adds a new component of the given type on the next open grid spot. */
    private static void spawn(String type) {
        int width;
        int height;
        if (type.equals("switch")) {
            width = SwitchInput.CARD_WIDTH;
            height = SwitchInput.CARD_HEIGHT;
        } else if (type.equals("clock")) {
            width = ClockInput.CARD_WIDTH;
            height = ClockInput.CARD_HEIGHT;
        } else if (type.equals("led")) {
            width = LedOutput.BOX_WIDTH;
            height = LedOutput.BOX_HEIGHT;
        } else if (type.equals("not")) {
            width = NotGate.GATE_WIDTH;
            height = NotGate.GATE_HEIGHT;
        } else if (type.equals("xor")) {
            width = XorGate.GATE_WIDTH;
            height = XorGate.GATE_HEIGHT;
        } else {
            width = AndGate.GATE_WIDTH;
            height = AndGate.GATE_HEIGHT;
        }

        // Each spawn goes to the first free cell, so new parts do not stack.
        int[] cell = board.findOpenCell(width, height);
        if (cell == null) {
            return;
        }
        int row = cell[0];
        int col = cell[1];

        CircuitComponent c;
        if (type.equals("switch")) {
            c = new SwitchInput(row, col, "Switch");
        } else if (type.equals("clock")) {
            c = new ClockInput(row, col, "CLOCK");
        } else if (type.equals("led")) {
            c = new LedOutput(row, col, "LED");
        } else if (type.equals("and")) {
            c = new AndGate(row, col, "AND");
        } else if (type.equals("or")) {
            c = new OrGate(row, col, "OR");
        } else if (type.equals("not")) {
            c = new NotGate(row, col, "NOT");
        } else {
            c = new XorGate(row, col, "XOR");
        }

        board.addComponent(c);
        board.stepSimulation();
        panel.repaint();
    }
}
