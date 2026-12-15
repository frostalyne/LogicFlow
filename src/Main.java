import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Main - starts the LogicFlow desktop window.
 * Builds a demo circuit with one SwitchInput wired to one LedOutput.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                createWindow();
            }
        });
    }

    private static void createWindow() {
        CircuitBoard board = new CircuitBoard();

        // Demo circuit: a switch on the left, an LED on the right.
        SwitchInput switchInput = new SwitchInput(8, 4, "Switch");
        LedOutput led = new LedOutput(7, 18, "LED");
        board.addComponent(switchInput);
        board.addComponent(led);
        board.addWire(new Wire(switchInput.getOutputPins().get(0), led.getInputPins().get(0)));
        board.stepSimulation();

        CircuitPanel panel = new CircuitPanel(board);

        JFrame frame = new JFrame("LogicFlow");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);
        frame.add(panel);
        frame.setVisible(true);
    }
}
