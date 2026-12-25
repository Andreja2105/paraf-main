package rs.praksa.grafik.controller;

import rs.praksa.grafik.model.Drawing;
import rs.praksa.grafik.model.Element;
import rs.praksa.grafik.model.ShapeElement;

import java.awt.Color;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public final class CanvasController implements MouseListener, MouseMotionListener, MouseWheelListener {

    public interface View {
        void showCoordinates(String text);
        void showMode(String text);
        void showStrokeWidth(int width);
        void selectMode(int mode);
        void refreshProperties();
        void refresh();
        void markDirty();
        void repaintCanvas();
    }

    public static final int MODE_SELECT = 0;
    public static final int MODE_RECTANGLE = 1;
    public static final int MODE_ELLIPSE = 2;
    public static final int MODE_LINE = 3;
    public static final int MODE_POLYGON = 4;
    public static final int MODE_PAN = 5;

    private final Supplier<Drawing> drawingSupplier;
    private final View view;

    private Element selectedElement;
    private final List<Element> selectedElements = new ArrayList<>();
    private int currentMode = MODE_SELECT;
    private double zoom = 1;
    private double panX;
    private double panY;
    private Color strokeColor = Color.BLACK;
    private Color fillColor;
    private int strokeWidth = 2;

    private List<Element> lastMovedElements;
    private double lastMoveDeltaX;
    private double lastMoveDeltaY;
    private ShapeElement lastResizedShape;
    private ShapeElement shapeBeforeResize;

    private boolean movingSelection;
    private boolean drawingShape;
    private ShapeElement shapePreview;
    private int previousMouseX;
    private int previousMouseY;
    private final List<double[]> polygonVertices = new ArrayList<>();
    private double polygonCursorX;
    private double polygonCursorY;
    private boolean boxSelecting;
    private double selectionStartX;
    private double selectionStartY;
    private double selectionEndX;
    private double selectionEndY;
    private boolean resizingShape;
    private int activeResizeHandleIndex = -1;
    private Rectangle2D boundsBeforeResize;
    private boolean panning;
    private double totalMoveDeltaX;
    private double totalMoveDeltaY;

    public CanvasController(Supplier<Drawing> drawingSupplier, View view) {
        this.drawingSupplier = drawingSupplier;
        this.view = view;
    }

    public Drawing getDrawing() {
        return drawingSupplier.get();
    }

    public Element getSelectedElement() {
        return selectedElement;
    }

    public List<Element> getSelectedElements() {
        return Collections.unmodifiableList(selectedElements);
    }

    public void clearSelection() {
        selectedElement = null;
        selectedElements.clear();
    }

    void selectGroup(Element group) {
        selectedElements.clear();
        selectedElement = group;
    }

    public void releaseSelectionFocus() {
        selectedElement = null;
    }

    void removeSelectedElement() {
        selectedElements.remove(selectedElement);
        selectedElement = null;
    }

    void changeMode(int mode) {
        currentMode = mode;
        if (currentMode != MODE_SELECT) {
            selectedElement = null;
        }
    }

    public double getZoom() {
        return zoom;
    }

    public double getPanX() {
        return panX;
    }

    public double getPanY() {
        return panY;
    }

    void setZoom(double zoom) {
        this.zoom = zoom;
    }

    void zoomIn() {
        zoom = Math.min(zoom * 1.1, 8);
    }

    void zoomOut() {
        zoom = Math.max(zoom / 1.1, 0.1);
    }

    public void resetView() {
        zoom = 1;
        panX = 0;
        panY = 0;
    }

    void fit(int width, int height) {
        Rectangle2D bounds = null;
        for (Element element : getDrawing().getElements()) {
            bounds = bounds == null ? element.getBounds() : bounds.createUnion(element.getBounds());
        }
        if (bounds == null) {
            return;
        }

        double fitZoom = Math.min(
                (width - 40) / Math.max(bounds.getWidth(), 1),
                (height - 40) / Math.max(bounds.getHeight(), 1)
        );
        zoom = Math.max(0.1, Math.min(fitZoom, 8));
        panX = 20 - bounds.getX() * zoom;
        panY = 20 - bounds.getY() * zoom;
    }

    public Color getStrokeColor() {
        return strokeColor;
    }

    public int getStrokeWidth() {
        return strokeWidth;
    }

    Color getFillColor() {
        return fillColor;
    }

    void setStrokeColor(Color color) {
        strokeColor = color;
    }

    void setStrokeWidth(int width) {
        strokeWidth = width;
    }

    void setFillColor(Color color) {
        fillColor = color;
    }

    public ShapeElement getPreview() {
        return shapePreview;
    }

    public Rectangle2D getSelectionBox() {
        if (!boxSelecting) {
            return null;
        }
        return new Rectangle2D.Double(
                Math.min(selectionStartX, selectionEndX),
                Math.min(selectionStartY, selectionEndY),
                Math.abs(selectionEndX - selectionStartX),
                Math.abs(selectionEndY - selectionStartY)
        );
    }

    public List<Line2D> getPolygonPreview() {
        if (currentMode != MODE_POLYGON || polygonVertices.isEmpty()) {
            return Collections.emptyList();
        }

        List<Line2D> lines = new ArrayList<>(polygonVertices.size());
        for (int i = 1; i < polygonVertices.size(); i++) {
            double[] from = polygonVertices.get(i - 1);
            double[] to = polygonVertices.get(i);
            lines.add(new Line2D.Double(from[0], from[1], to[0], to[1]));
        }
        double[] last = polygonVertices.get(polygonVertices.size() - 1);
        lines.add(new Line2D.Double(last[0], last[1], polygonCursorX, polygonCursorY));
        return lines;
    }

    public String getStatus() {
        if (resizingShape) {
            return "Resizing";
        }
        if (movingSelection) {
            return "Moving";
        }
        if (boxSelecting) {
            return "Selection box";
        }
        if (currentMode == MODE_PAN) {
            return "Panning";
        }
        if (currentMode == MODE_POLYGON) {
            return "Polygon: " + polygonVertices.size() + " vertices";
        }
        if (currentMode == MODE_RECTANGLE) {
            return "Drawing a rectangle";
        }
        if (currentMode == MODE_ELLIPSE) {
            return "Drawing an ellipse";
        }
        if (currentMode == MODE_LINE) {
            return "Drawing a line";
        }
        return "Selection";
    }

    void cancel() {
        if (!polygonVertices.isEmpty()) {
            polygonVertices.clear();
        } else if (shapePreview != null) {
            shapePreview = null;
            drawingShape = false;
        } else if (lastMovedElements != null) {
            for (Element element : lastMovedElements) {
                element.move(-lastMoveDeltaX, -lastMoveDeltaY);
            }
            lastMovedElements = null;
        } else if (lastResizedShape != null) {
            lastResizedShape.restoreGeometryFrom(shapeBeforeResize);
            lastResizedShape = null;
        }
    }

    @Override
    public void mousePressed(MouseEvent event) {
        double drawingX = (event.getX() - panX) / zoom;
        double drawingY = (event.getY() - panY) / zoom;
        if (currentMode == MODE_SELECT) {
            // Resize handles take priority over shape selection.
            if (selectedElement instanceof ShapeElement && selectedElements.size() <= 1) {
                int handleIndex = findResizeHandle(drawingX, drawingY);
                if (handleIndex >= 0) {
                    resizingShape = true;
                    activeResizeHandleIndex = handleIndex;
                    boundsBeforeResize = selectedElement.getBounds();
                    shapeBeforeResize = ((ShapeElement) selectedElement).copy();
                    view.showMode(getStatus());
                    view.repaintCanvas();
                    return;
                }
            }
            Element hitElement = null;
            List<Element> elements = getDrawing().getElements();
            // Check the topmost element first.
            for (int i = elements.size() - 1; i >= 0; i--) {
                if (elements.get(i).contains(drawingX, drawingY)) {
                    hitElement = elements.get(i);
                    break;
                }
            }
            if (event.isControlDown()) {
                // Ctrl-click toggles membership in the selection.
                if (hitElement != null) {
                    if (selectedElements.contains(hitElement)) {
                        selectedElements.remove(hitElement);
                    } else {
                        selectedElements.add(hitElement);
                    }
                }
                selectedElement = hitElement;
            } else if (hitElement != null && selectedElements.contains(hitElement)) {
                selectedElement = hitElement; // Keep the selection together for dragging.
            } else {
                selectedElement = hitElement;
                selectedElements.clear();
                if (selectedElement != null) {
                    selectedElements.add(selectedElement);
                }
            }
            if (selectedElement != null) {
                movingSelection = true;
                previousMouseX = event.getX();
                previousMouseY = event.getY();
                totalMoveDeltaX = 0;
                totalMoveDeltaY = 0;
                view.showStrokeWidth(selectedElement.getStrokeWidth());
            } else if (!event.isControlDown()) {
                boxSelecting = true;
                selectionStartX = drawingX;
                selectionStartY = drawingY;
                selectionEndX = drawingX;
                selectionEndY = drawingY;
            }
            view.refreshProperties();
        } else if (currentMode == MODE_RECTANGLE || currentMode == MODE_ELLIPSE || currentMode == MODE_LINE) {
            shapePreview = new ShapeElement();
            shapePreview.shapeType = currentMode; // Drawing modes and shape types share the same IDs.
            shapePreview.originX = drawingX;
            shapePreview.originY = drawingY;
            if (currentMode == MODE_LINE) {
                shapePreview.widthOrEndX = drawingX;
                shapePreview.heightOrEndY = drawingY;
            }
            shapePreview.strokeColor = strokeColor;
            shapePreview.fillColor = currentMode == MODE_LINE ? null : fillColor;
            shapePreview.strokeWidth = strokeWidth;
            drawingShape = true;
        } else if (currentMode == MODE_PAN) {
            panning = true;
            previousMouseX = event.getX();
            previousMouseY = event.getY();
        } else if (currentMode == MODE_POLYGON) {
            if (event.getClickCount() == 2 && polygonVertices.size() >= 3) {
                finishPolygon();
            } else if (polygonVertices.size() >= 3
                    && Math.abs(drawingX - polygonVertices.get(0)[0]) < 8
                    && Math.abs(drawingY - polygonVertices.get(0)[1]) < 8) {
                // Clicking near the first vertex closes the polygon.
                finishPolygon();
            } else if (event.getClickCount() == 1) {
                polygonVertices.add(new double[] { drawingX, drawingY });
            }
        }
        view.showMode(getStatus());
        view.repaintCanvas();
    }

    @Override
    public void mouseDragged(MouseEvent event) {
        double drawingX = (event.getX() - panX) / zoom;
        double drawingY = (event.getY() - panY) / zoom;
        view.showCoordinates((int) drawingX + ", " + (int) drawingY);

        if (resizingShape && selectedElement instanceof ShapeElement) {
            ShapeElement shape = (ShapeElement) selectedElement;
            Rectangle2D resizedBounds = getResizedBounds(boundsBeforeResize, activeResizeHandleIndex, drawingX, drawingY);
            shape.restoreGeometryFrom(shapeBeforeResize);
            shape.resize(boundsBeforeResize, resizedBounds);
            view.markDirty();
        } else if (boxSelecting) {
            selectionEndX = drawingX;
            selectionEndY = drawingY;
        } else if (panning) {
            panX += event.getX() - previousMouseX;
            panY += event.getY() - previousMouseY;
            previousMouseX = event.getX();
            previousMouseY = event.getY();
        } else if (currentMode == MODE_SELECT && movingSelection && selectedElement != null) {
            // FIXME: Dragging uses screen coordinates, so movement is inaccurate when zoomed.
            int deltaX = event.getX() - previousMouseX;
            int deltaY = event.getY() - previousMouseY;
            if (selectedElements.contains(selectedElement)) {
                for (Element element : selectedElements) {
                    element.move(deltaX, deltaY);
                }
            } else {
                selectedElement.move(deltaX, deltaY);
            }
            totalMoveDeltaX += deltaX;
            totalMoveDeltaY += deltaY;
            previousMouseX = event.getX();
            previousMouseY = event.getY();
            view.markDirty();
        } else if (drawingShape && shapePreview != null) {
            if (shapePreview.shapeType == MODE_LINE) {
                shapePreview.widthOrEndX = drawingX;
                shapePreview.heightOrEndY = drawingY;
            } else {
                shapePreview.widthOrEndX = drawingX - shapePreview.originX;
                shapePreview.heightOrEndY = drawingY - shapePreview.originY;
                if (event.isShiftDown()) { // Constrain the shape to a square or circle.
                    shapePreview.heightOrEndY = shapePreview.widthOrEndX;
                }
            }
        }
        view.showMode(getStatus());
        view.repaintCanvas();
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        if (drawingShape && shapePreview != null) {
            normalizeShapeDimensions(shapePreview);
            // Ignore accidental clicks.
            if (shapePreview.getBounds().getWidth() > 2 || shapePreview.getBounds().getHeight() > 2) {
                getDrawing().add(shapePreview);
                selectedElement = shapePreview;
                selectedElements.clear();
                selectedElements.add(shapePreview);
                currentMode = MODE_SELECT;
                view.selectMode(MODE_SELECT);
            }
            shapePreview = null;
            drawingShape = false;
        }
        if (boxSelecting) {
            Rectangle2D selectionBox = getSelectionBox();
            selectedElements.clear();
            for (Element element : getDrawing().getElements()) {
                if (selectionBox.contains(element.getBounds())) {
                    selectedElements.add(element);
                }
            }
            selectedElement = selectedElements.isEmpty()
                    ? null : selectedElements.get(selectedElements.size() - 1);
            boxSelecting = false;
        }
        if (resizingShape) {
            lastResizedShape = (ShapeElement) selectedElement;
            lastMovedElements = null;
            resizingShape = false;
        }
        // A plain click without dragging selects only the clicked element.
        if (movingSelection && totalMoveDeltaX == 0 && totalMoveDeltaY == 0 && !event.isControlDown()) {
            selectedElements.clear();
            selectedElements.add(selectedElement);
        }
        if (movingSelection && (totalMoveDeltaX != 0 || totalMoveDeltaY != 0)) {
            lastMovedElements = new ArrayList<>();
            if (selectedElements.contains(selectedElement)) {
                lastMovedElements.addAll(selectedElements);
            } else {
                lastMovedElements.add(selectedElement);
            }
            lastMoveDeltaX = totalMoveDeltaX;
            lastMoveDeltaY = totalMoveDeltaY;
            lastResizedShape = null;
        }
        panning = false;
        movingSelection = false;
        view.refreshProperties();
        view.refresh();
    }

    public static double[][] getResizeHandlePositions(Rectangle2D bounds) {
        double left = bounds.getMinX();
        double top = bounds.getMinY();
        double right = bounds.getMaxX();
        double bottom = bounds.getMaxY();
        double centerX = bounds.getCenterX();
        double centerY = bounds.getCenterY();
        return new double[][] {
                { left, top }, { centerX, top }, { right, top }, { right, centerY },
                { right, bottom }, { centerX, bottom }, { left, bottom }, { left, centerY }
        };
    }

    private int findResizeHandle(double drawingX, double drawingY) {
        double[][] handlePositions = getResizeHandlePositions(selectedElement.getBounds());
        double hitTolerance = 5 / zoom;
        for (int index = 0; index < handlePositions.length; index++) {
            double[] position = handlePositions[index];
            if (Math.abs(drawingX - position[0]) <= hitTolerance
                    && Math.abs(drawingY - position[1]) <= hitTolerance) {
                return index;
            }
        }
        return -1;
    }

    private Rectangle2D getResizedBounds(Rectangle2D originalBounds, int handleIndex, double drawingX, double drawingY) {
        double left = originalBounds.getMinX();
        double top = originalBounds.getMinY();
        double right = originalBounds.getMaxX();
        double bottom = originalBounds.getMaxY();
        if (handleIndex == 0 || handleIndex == 6 || handleIndex == 7) {
            left = drawingX;
        }
        if (handleIndex == 2 || handleIndex == 3 || handleIndex == 4) {
            right = drawingX;
        }
        if (handleIndex == 0 || handleIndex == 1 || handleIndex == 2) {
            top = drawingY;
        }
        if (handleIndex == 4 || handleIndex == 5 || handleIndex == 6) {
            bottom = drawingY;
        }
        return new Rectangle2D.Double(
                Math.min(left, right), Math.min(top, bottom),
                Math.max(Math.abs(right - left), 1), Math.max(Math.abs(bottom - top), 1)
        );
    }

    private void finishPolygon() {
        ShapeElement polygon = new ShapeElement();
        polygon.shapeType = MODE_POLYGON;
        polygon.vertexXCoordinates = new double[polygonVertices.size()];
        polygon.vertexYCoordinates = new double[polygonVertices.size()];
        for (int i = 0; i < polygonVertices.size(); i++) {
            polygon.vertexXCoordinates[i] = polygonVertices.get(i)[0];
            polygon.vertexYCoordinates[i] = polygonVertices.get(i)[1];
        }
        polygon.strokeColor = strokeColor;
        polygon.fillColor = fillColor;
        polygon.strokeWidth = strokeWidth;
        getDrawing().add(polygon);
        selectedElement = polygon;
        selectedElements.clear();
        selectedElements.add(polygon);
        polygonVertices.clear();
        currentMode = MODE_SELECT;
        view.selectMode(MODE_SELECT);
    }

    private void normalizeShapeDimensions(ShapeElement shape) {
        if (shape.shapeType == MODE_LINE) {
            return;
        }
        if (shape.widthOrEndX < 0) {
            shape.originX += shape.widthOrEndX;
            shape.widthOrEndX = -shape.widthOrEndX;
        }
        if (shape.heightOrEndY < 0) {
            shape.originY += shape.heightOrEndY;
            shape.heightOrEndY = -shape.heightOrEndY;
        }
    }

    @Override
    public void mouseMoved(MouseEvent event) {
        view.showCoordinates((int) ((event.getX() - panX) / zoom) + ", " + (int) ((event.getY() - panY) / zoom));
        if (currentMode == MODE_POLYGON && !polygonVertices.isEmpty()) {
            polygonCursorX = (event.getX() - panX) / zoom;
            polygonCursorY = (event.getY() - panY) / zoom;
            view.repaintCanvas();
        }
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent event) {
        // Zoom is anchored at the top-left corner.
        if (event.getWheelRotation() < 0) {
            zoomIn();
        } else {
            zoomOut();
        }
        view.refresh();
    }

    @Override
    public void mouseClicked(MouseEvent event) {
    }

    @Override
    public void mouseEntered(MouseEvent event) {
    }

    @Override
    public void mouseExited(MouseEvent event) {
        view.showCoordinates(" ");
    }
}
