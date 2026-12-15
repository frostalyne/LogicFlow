import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;

/**
 * CircuitPanel - the drawing canvas for the circuit.
 * Paints the dark blueprint grid, then wires and components.
 * Clicking a SwitchInput toggles it and re-runs the simulation.
 */
public class CircuitPanel extends JPanel {
    public static final Color BACKGROUND = new Color(0x1E222A);
    private static final Color DOT_COLOR = new Color(0x333C4A);

    private CircuitBoard board;

    public CircuitPanel(CircuitBoard board) {
        this.board = board;
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(
                CircuitBoard.COLS * CircuitBoard.CELL_SIZE,
                CircuitBoard.ROWS * CircuitBoard.CELL_SIZE));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        });
    }

    /** Toggles the first switch under the click, then updates the simulation. */
    private void handleClick(int mouseX, int mouseY) {
        for (CircuitComponent c : board.getComponents()) {
            if (c instanceof SwitchInput && c.contains(mouseX, mouseY)) {
                SwitchInput sw = (SwitchInput) c;
                sw.toggle();
                board.stepSimulation();
                repaint();
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Blueprint dot grid: one small dot at each cell corner.
        g2.setColor(DOT_COLOR);
        for (int gx = 0; gx <= getWidth(); gx += CircuitBoard.CELL_SIZE) {
            for (int gy = 0; gy <= getHeight(); gy += CircuitBoard.CELL_SIZE) {
                g2.fillOval(gx - 1, gy - 1, 3, 3);
            }
        }

        // Wires are drawn under components so pin dots sit on top.
        for (Wire w : board.getWires()) {
            w.draw(g2);
        }
        for (CircuitComponent c : board.getComponents()) {
            c.draw(g2);
        }
    }
}
