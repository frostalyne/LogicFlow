import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Main - starts the LogicFlow desktop window.
 * Builds a demo circuit (one Switch wired to one LED) and a dark toolbar
 * that spawns new Switch, LED, AND, OR, NOT, XOR, and Clock components on
 * open grid cells. Play/Pause runs a 600ms clock timer; Step runs one tick.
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

        JFrame frame = new JFrame("LogicFlow");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.add(createToolbar(), BorderLayout.NORTH);
        frame.add(panel, BorderLayout.CENTER);
        frame.setVisible(true);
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
                if (simTimer.isRunning()) {
                    simTimer.stop();
                    playPauseButton.setText("Play");
                } else {
                    simTimer.start();
                    playPauseButton.setText("Pause");
                }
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
