import java.awt.Color;
import java.awt.Cursor;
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
 * Dragging any component moves it smoothly and snaps it to an open grid
 * cell on release. A quick click on a SwitchInput toggles it instead.
 */
public class CircuitPanel extends JPanel {
    public static final Color BACKGROUND = new Color(0x1E222A);
    private static final Color DOT_COLOR = new Color(0x333C4A);
    private static final int DRAG_THRESHOLD = 4;

    private CircuitBoard board;

    // Drag state for the current mouse gesture.
    private CircuitComponent pressedComponent;
    private CircuitComponent draggedComponent;
    private boolean dragging;
    private int pressX;
    private int pressY;
    private int dragOffsetX;
    private int dragOffsetY;
    private int originalRow;
    private int originalCol;

    public CircuitPanel(CircuitBoard board) {
        this.board = board;
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(
                CircuitBoard.COLS * CircuitBoard.CELL_SIZE,
                CircuitBoard.ROWS * CircuitBoard.CELL_SIZE));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handlePress(e.getX(), e.getY());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleRelease(e.getX(), e.getY());
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                handleDrag(e.getX(), e.getY());
            }
        });
    }

    /** Remembers the topmost component under the press point for a possible drag. */
    private void handlePress(int mouseX, int mouseY) {
        pressedComponent = findComponentUnderMouse(mouseX, mouseY);
        draggedComponent = null;
        dragging = false;
        if (pressedComponent != null) {
            pressX = mouseX;
            pressY = mouseY;
            dragOffsetX = mouseX - pressedComponent.getX();
            dragOffsetY = mouseY - pressedComponent.getY();
        }
    }

    /** Moves the pressed component smoothly once the mouse has clearly moved. */
    private void handleDrag(int mouseX, int mouseY) {
        if (pressedComponent == null) {
            return;
        }
        if (!dragging) {
            if (Math.abs(mouseX - pressX) < DRAG_THRESHOLD
                    && Math.abs(mouseY - pressY) < DRAG_THRESHOLD) {
                return;
            }
            dragging = true;
            draggedComponent = pressedComponent;
            originalRow = draggedComponent.getRow();
            originalCol = draggedComponent.getCol();
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        }
        int maxX = CircuitBoard.COLS * CircuitBoard.CELL_SIZE - draggedComponent.getWidth();
        int maxY = CircuitBoard.ROWS * CircuitBoard.CELL_SIZE - draggedComponent.getHeight();
        int newX = clamp(mouseX - dragOffsetX, 0, Math.max(0, maxX));
        int newY = clamp(mouseY - dragOffsetY, 0, Math.max(0, maxY));
        draggedComponent.setPixelPosition(newX, newY);
        repaint();
    }

    /** Snaps a dragged component on release, or toggles a quickly clicked switch. */
    private void handleRelease(int mouseX, int mouseY) {
        if (dragging && draggedComponent != null) {
            boolean moved = board.snapComponent(
                    draggedComponent, draggedComponent.getX(), draggedComponent.getY());
            if (moved) {
                board.stepSimulation();
            } else {
                // No open cell: put the component back where it started.
                if (!board.moveComponent(draggedComponent, originalRow, originalCol)) {
                    draggedComponent.setPixelPosition(
                            originalCol * CircuitBoard.CELL_SIZE,
                            originalRow * CircuitBoard.CELL_SIZE);
                }
            }
            repaint();
        } else if (pressedComponent instanceof SwitchInput
                && pressedComponent.contains(mouseX, mouseY)) {
            SwitchInput sw = (SwitchInput) pressedComponent;
            sw.toggle();
            board.stepSimulation();
            repaint();
        }
        setCursor(Cursor.getDefaultCursor());
        pressedComponent = null;
        draggedComponent = null;
        dragging = false;
    }

    /** Returns the topmost component that contains the given point, or null. */
    private CircuitComponent findComponentUnderMouse(int mouseX, int mouseY) {
        for (int i = board.getComponents().size() - 1; i >= 0; i--) {
            CircuitComponent c = board.getComponents().get(i);
            if (c.contains(mouseX, mouseY)) {
                return c;
            }
        }
        return null;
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
