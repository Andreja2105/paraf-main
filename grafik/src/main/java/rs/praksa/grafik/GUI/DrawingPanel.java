package rs.praksa.grafik.GUI;

import rs.praksa.grafik.controller.CanvasController;
import rs.praksa.grafik.model.Element;
import rs.praksa.grafik.model.ShapeElement;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class DrawingPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final double SELECTION_OUTLINE_PADDING = 3;
    private static final double RESIZE_HANDLE_SIZE_PIXELS = 8;
    private static final BasicStroke SELECTION_OUTLINE_STROKE =
            new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 4, 4 }, 0);
    private static final BasicStroke SELECTION_BOX_STROKE =
            new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 2, 2 }, 0);

    private final CanvasController canvasController;

    public DrawingPanel(CanvasController canvasController) {
        this.canvasController = canvasController;
        setBackground(Color.WHITE);
        addMouseListener(canvasController);
        addMouseMotionListener(canvasController);
        addMouseWheelListener(canvasController);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D canvasGraphics = (Graphics2D) graphics;
        canvasGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double zoomFactor = canvasController.getZoom();
        canvasGraphics.translate(canvasController.getPanX(), canvasController.getPanY());
        canvasGraphics.scale(zoomFactor, zoomFactor);

        for (Element element : canvasController.getDrawing().getElements()) {
            element.draw(canvasGraphics);
        }

        Element selectedElement = canvasController.getSelectedElement();
        List<Element> selectedElements = canvasController.getSelectedElements();
        ShapeElement shapePreview = canvasController.getPreview();
        if (shapePreview != null) {
            shapePreview.draw(canvasGraphics);
        }

        if (selectedElement != null) {
            drawSelectionOutline(canvasGraphics, selectedElement.getBounds());
        }
        for (Element element : selectedElements) {
            if (element != selectedElement) {
                drawSelectionOutline(canvasGraphics, element.getBounds());
            }
        }

        if (selectedElement instanceof ShapeElement && selectedElements.size() <= 1) {
            double handleSize = RESIZE_HANDLE_SIZE_PIXELS / zoomFactor;
            canvasGraphics.setStroke(new BasicStroke((float) (1 / zoomFactor)));
            for (double[] handlePosition : CanvasController.getResizeHandlePositions(selectedElement.getBounds())) {
                Rectangle2D handleBounds = new Rectangle2D.Double(
                        handlePosition[0] - handleSize / 2,
                        handlePosition[1] - handleSize / 2,
                        handleSize,
                        handleSize
                );
                canvasGraphics.setColor(Color.WHITE);
                canvasGraphics.fill(handleBounds);
                canvasGraphics.setColor(Color.BLUE);
                canvasGraphics.draw(handleBounds);
            }
        }

        Rectangle2D selectionBox = canvasController.getSelectionBox();
        if (selectionBox != null) {
            canvasGraphics.setColor(Color.GRAY);
            canvasGraphics.setStroke(SELECTION_BOX_STROKE);
            canvasGraphics.draw(selectionBox);
        }

        List<Line2D> polygonPreview = canvasController.getPolygonPreview();
        if (!polygonPreview.isEmpty()) {
            canvasGraphics.setColor(canvasController.getStrokeColor());
            canvasGraphics.setStroke(new BasicStroke(canvasController.getStrokeWidth()));
            for (Line2D segment : polygonPreview) {
                canvasGraphics.draw(segment);
            }
        }
    }

    private void drawSelectionOutline(Graphics2D canvasGraphics, Rectangle2D bounds) {
        canvasGraphics.setColor(Color.BLUE);
        canvasGraphics.setStroke(SELECTION_OUTLINE_STROKE);
        canvasGraphics.draw(new Rectangle2D.Double(
                bounds.getX() - SELECTION_OUTLINE_PADDING,
                bounds.getY() - SELECTION_OUTLINE_PADDING,
                bounds.getWidth() + 2 * SELECTION_OUTLINE_PADDING,
                bounds.getHeight() + 2 * SELECTION_OUTLINE_PADDING
        ));
    }
}
