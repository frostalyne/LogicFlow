import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * CircuitPanel - the drawing canvas for the circuit.
 * Paints the dark blueprint grid, then wires and components.
 * Dragging a component moves it smoothly and snaps it to an open grid cell
 * on release. Dragging from an output pin draws a live preview wire and
 * connects it to a free input pin on release. A quick click on a SwitchInput
 * toggles it. Clicking a component or a wire selects it. Delete, Backspace,
 * or a right-click removes the selected component or wire.
 */
public class CircuitPanel extends JPanel {
    public static final Color BACKGROUND = new Color(0x1E222A);
    private static final Color DOT_COLOR = new Color(0x333C4A);
    private static final Color SIGNAL_COLOR = new Color(0x22D3EE);
    private static final Color HOVER_COLOR = new Color(0x67E8F9);
    private static final Color SELECTION_GLOW_COLOR = new Color(103, 232, 249, 80);
    private static final Color SELECTION_COLOR = new Color(0xE0F7FF);
    private static final int DRAG_THRESHOLD = 4;
    private static final int HOVER_RING_RADIUS = 10;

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

    // Wiring state: source pin while dragging a preview wire.
    private Pin wireSource;
    private int previewX;
    private int previewY;

    // Pin under the cursor for the hover ring.
    private Pin hoveredPin;

    // Current selection. At most one of these is non-null.
    private CircuitComponent selectedComponent;
    private Wire selectedWire;

    /** Creates the canvas for the given board and installs mouse and key handlers. */
    public CircuitPanel(CircuitBoard board) {
        this.board = board;
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(
                CircuitBoard.COLS * CircuitBoard.CELL_SIZE,
                CircuitBoard.ROWS * CircuitBoard.CELL_SIZE));
        setFocusable(true);

        // Delete and Backspace remove the selected component or wire.
        InputMap inputMap = getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteSelection");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "deleteSelection");
        actionMap.put("deleteSelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelection();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                handlePress(e.getX(), e.getY(), SwingUtilities.isRightMouseButton(e));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleRelease(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (wireSource == null && hoveredPin != null) {
                    hoveredPin = null;
                    repaint();
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                handleDrag(e.getX(), e.getY());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                handleMove(e.getX(), e.getY());
            }
        });
    }

    /**
     * Output pin presses start a wire preview and take priority over
     * component drag hitboxes. Other presses select the component or wire
     * under the mouse and pick a component to drag. A right-click deletes
     * the component, or else the wire, under the mouse.
     */
    private void handlePress(int mouseX, int mouseY, boolean rightClick) {
        pressedComponent = null;
        draggedComponent = null;
        dragging = false;
        wireSource = null;

        if (rightClick) {
            handleRightClick(mouseX, mouseY);
            return;
        }

        Pin outputPin = findOutputPinAt(mouseX, mouseY);
        if (outputPin != null) {
            wireSource = outputPin;
            previewX = mouseX;
            previewY = mouseY;
            hoveredPin = outputPin;
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            repaint();
            return;
        }

        pressedComponent = findComponentUnderMouse(mouseX, mouseY);
        if (pressedComponent != null) {
            selectedComponent = pressedComponent;
            selectedWire = null;
            pressX = mouseX;
            pressY = mouseY;
            dragOffsetX = mouseX - pressedComponent.getX();
            dragOffsetY = mouseY - pressedComponent.getY();
        } else {
            Wire hitWire = findWireNear(mouseX, mouseY);
            if (hitWire != null) {
                selectedWire = hitWire;
                selectedComponent = null;
            } else {
                selectedComponent = null;
                selectedWire = null;
            }
        }
        hoveredPin = findPinAt(mouseX, mouseY);
        repaint();
    }

    /** Right-click deletes the component, or else the wire, under the point. */
    private void handleRightClick(int mouseX, int mouseY) {
        CircuitComponent c = findComponentUnderMouse(mouseX, mouseY);
        if (c != null) {
            deleteComponent(c);
            return;
        }
        Wire w = findWireNear(mouseX, mouseY);
        if (w != null) {
            deleteWire(w);
        } else {
            clearSelection();
        }
    }

    /** Returns the selected component, or null. */
    public CircuitComponent getSelectedComponent() {
        return selectedComponent;
    }

    /** Returns the selected wire, or null. */
    public Wire getSelectedWire() {
        return selectedWire;
    }

    /**
     * Runs one simulation tick: pulses every ClockInput, steps the board,
     * and repaints the canvas.
     */
    public void runSimulationTick() {
        for (CircuitComponent c : board.getComponents()) {
            if (c instanceof ClockInput) {
                ((ClockInput) c).pulse();
            }
        }
        board.stepSimulation();
        repaint();
    }

    /** Clears the current selection and repaints. */
    public void clearSelection() {
        selectedComponent = null;
        selectedWire = null;
        repaint();
    }

    /** Deletes the selected component, or else the selected wire. */
    private void deleteSelection() {
        if (selectedComponent != null) {
            deleteComponent(selectedComponent);
        } else if (selectedWire != null) {
            deleteWire(selectedWire);
        }
    }

    /** Removes a component and its connected wires from the board. */
    private void deleteComponent(CircuitComponent c) {
        if (c == null) {
            return;
        }
        if (selectedComponent == c) {
            selectedComponent = null;
        }
        if (selectedWire != null
                && (selectedWire.getSource().getParent() == c
                || selectedWire.getTarget().getParent() == c)) {
            selectedWire = null;
        }
        board.deleteComponent(c);
        hoveredPin = null;
        repaint();
    }

    /** Removes a wire from the board. */
    private void deleteWire(Wire w) {
        if (w == null) {
            return;
        }
        if (selectedWire == w) {
            selectedWire = null;
        }
        board.deleteWire(w);
        repaint();
    }

    /** Returns the topmost wire whose curve is near the point, or null. */
    private Wire findWireNear(int mouseX, int mouseY) {
        for (int i = board.getWires().size() - 1; i >= 0; i--) {
            Wire w = board.getWires().get(i);
            if (w.isNear(mouseX, mouseY)) {
                return w;
            }
        }
        return null;
    }

    /** Moves the pressed component smoothly or stretches the wire preview. */
    private void handleDrag(int mouseX, int mouseY) {
        if (wireSource != null) {
            previewX = mouseX;
            previewY = mouseY;
            hoveredPin = findPinAt(mouseX, mouseY);
            repaint();
            return;
        }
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
            hoveredPin = null;
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        }
        int maxX = CircuitBoard.COLS * CircuitBoard.CELL_SIZE - draggedComponent.getWidth();
        int maxY = CircuitBoard.ROWS * CircuitBoard.CELL_SIZE - draggedComponent.getHeight();
        int newX = clamp(mouseX - dragOffsetX, 0, Math.max(0, maxX));
        int newY = clamp(mouseY - dragOffsetY, 0, Math.max(0, maxY));
        draggedComponent.setPixelPosition(newX, newY);
        repaint();
    }

    /** Updates the hovered pin when the mouse moves without a button pressed. */
    private void handleMove(int mouseX, int mouseY) {
        if (pressedComponent != null || wireSource != null) {
            return;
        }
        Pin pin = findPinAt(mouseX, mouseY);
        if (pin != hoveredPin) {
            hoveredPin = pin;
            repaint();
        }
    }

    /**
     * Finishes a wire drag, snaps a dragged component, or toggles a quickly
     * clicked switch.
     */
    private void handleRelease(int mouseX, int mouseY) {
        if (wireSource != null) {
            Pin target = findInputPinAt(mouseX, mouseY);
            if (target != null
                    && target.getParent() != wireSource.getParent()
                    && !board.hasIncomingWire(target)) {
                board.connectPins(wireSource, target);
            }
            wireSource = null;
            hoveredPin = findPinAt(mouseX, mouseY);
            setCursor(Cursor.getDefaultCursor());
            repaint();
            return;
        }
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
        hoveredPin = findPinAt(mouseX, mouseY);
        repaint();
    }

    /** Returns the topmost output pin under the point, or null. */
    private Pin findOutputPinAt(int mouseX, int mouseY) {
        for (int i = board.getComponents().size() - 1; i >= 0; i--) {
            CircuitComponent c = board.getComponents().get(i);
            for (Pin p : c.getOutputPins()) {
                if (p.contains(mouseX, mouseY)) {
                    return p;
                }
            }
        }
        return null;
    }

    /** Returns the topmost input pin under the point, or null. */
    private Pin findInputPinAt(int mouseX, int mouseY) {
        for (int i = board.getComponents().size() - 1; i >= 0; i--) {
            CircuitComponent c = board.getComponents().get(i);
            for (Pin p : c.getInputPins()) {
                if (p.contains(mouseX, mouseY)) {
                    return p;
                }
            }
        }
        return null;
    }

    /** Returns any pin under the point (inputs checked before outputs), or null. */
    private Pin findPinAt(int mouseX, int mouseY) {
        Pin input = findInputPinAt(mouseX, mouseY);
        if (input != null) {
            return input;
        }
        return findOutputPinAt(mouseX, mouseY);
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

    /** Paints the grid, wires, components, selection glow, wire preview, and hover ring. */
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
            w.draw(g2, w == selectedWire);
        }
        for (CircuitComponent c : board.getComponents()) {
            c.draw(g2);
        }

        drawSelectedComponent(g2);
        drawWirePreview(g2);
        drawHoverRing(g2);
    }

    /** Paints a crisp glowing border around the selected component. */
    private void drawSelectedComponent(Graphics2D g2) {
        if (selectedComponent == null) {
            return;
        }
        int pad = 5;
        int x = selectedComponent.getX() - pad;
        int y = selectedComponent.getY() - pad;
        int w = selectedComponent.getWidth() + pad * 2;
        int h = selectedComponent.getHeight() + pad * 2;
        int arc = 14;
        g2.setColor(SELECTION_GLOW_COLOR);
        g2.setStroke(new BasicStroke(7f));
        g2.drawRoundRect(x, y, w, h, arc, arc);
        g2.setColor(SELECTION_COLOR);
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawRoundRect(x, y, w, h, arc, arc);
    }

    /** Paints a dashed glowing cyan preview curve from the source pin to the cursor. */
    private void drawWirePreview(Graphics2D g2) {
        if (wireSource == null) {
            return;
        }
        int x1 = wireSource.getWorldX();
        int y1 = wireSource.getWorldY();
        int x2 = previewX;
        int y2 = previewY;

        int curve = Math.max(40, Math.abs(x2 - x1) / 2);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x1, y1);
        path.curveTo(x1 + curve, y1, x2 - curve, y2, x2, y2);

        // Soft dashed glow under a brighter dashed core.
        g2.setColor(new Color(34, 211, 238, 70));
        g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[] { 8f, 8f }, 0f));
        g2.draw(path);

        g2.setColor(SIGNAL_COLOR);
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[] { 8f, 6f }, 0f));
        g2.draw(path);
    }

    /** Paints a larger ring around the pin under the cursor. */
    private void drawHoverRing(Graphics2D g2) {
        if (hoveredPin == null) {
            return;
        }
        int px = hoveredPin.getWorldX();
        int py = hoveredPin.getWorldY();
        int r = HOVER_RING_RADIUS;
        g2.setColor(new Color(34, 211, 238, 80));
        g2.setStroke(new BasicStroke(6f));
        g2.drawOval(px - r, py - r, r * 2, r * 2);
        g2.setColor(HOVER_COLOR);
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(px - r, py - r, r * 2, r * 2);
    }
}
