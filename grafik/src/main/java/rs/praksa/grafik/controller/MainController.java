package rs.praksa.grafik.controller;

import rs.praksa.grafik.GUI.Main;
import rs.praksa.grafik.model.Drawing;
import rs.praksa.grafik.model.Element;
import rs.praksa.grafik.model.Group;
import rs.praksa.grafik.model.ShapeElement;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

public final class MainController implements ActionListener {

    public static final String CHANGE_MODE = "changeMode";
    public static final String CHOOSE_STROKE_COLOR = "chooseStrokeColor";
    public static final String CHOOSE_FILL_COLOR = "chooseFillColor";
    public static final String NEW_DRAWING = "newDrawing";
    public static final String OPEN_DRAWING = "openDrawing";
    public static final String SAVE_DRAWING = "saveDrawing";
    public static final String SAVE_DRAWING_AS = "saveDrawingAs";
    public static final String CREATE_BACKUP = "createBackup";
    public static final String RESTORE_BACKUP = "restoreBackup";
    public static final String EXPORT_PNG = "exportPng";
    public static final String CLOSE_APPLICATION = "closeApplication";
    public static final String DELETE_SELECTION = "deleteSelection";
    public static final String GROUP_SELECTION = "groupSelection";
    public static final String UNGROUP_SELECTION = "ungroupSelection";
    public static final String ROTATE_LEFT = "rotateLeft";
    public static final String ROTATE_RIGHT = "rotateRight";
    public static final String ZOOM_IN = "zoomIn";
    public static final String ZOOM_OUT = "zoomOut";
    public static final String RESET_ZOOM = "resetZoom";
    public static final String APPLY_ZOOM = "applyZoom";
    public static final String CANCEL = "cancel";
    public static final String FIT_DRAWING = "fitDrawing";
    public static final String EXPORT_JSON = "exportJson";
    public static final String IMPORT_JSON = "importJson";
    public static final String DELETE_SAVED_DRAWING = "deleteSavedDrawing";
    public static final String ABOUT = "about";

    private static final double ROTATION_STEP_DEGREES = 90;
    private static final double DEFAULT_ZOOM = 1;

    private final Main mainWindow;
    private final CanvasController canvasController;

    public MainController(Main mainWindow, CanvasController canvasController) {
        this.mainWindow = mainWindow;
        this.canvasController = canvasController;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        String command = event.getActionCommand();
        switch (command) {
            case CHANGE_MODE:
                canvasController.changeMode(mainWindow.selectedMode());
                break;
            case CHOOSE_STROKE_COLOR:
                chooseStrokeColor();
                break;
            case CHOOSE_FILL_COLOR:
                canvasController.setFillColor(mainWindow.chooseColor("Choose fill color", canvasController.getFillColor()));
                break;
            case NEW_DRAWING:
                mainWindow.newDrawing();
                break;
            case OPEN_DRAWING:
                mainWindow.openDrawing();
                break;
            case SAVE_DRAWING:
                mainWindow.saveDrawing(false);
                break;
            case SAVE_DRAWING_AS:
                mainWindow.saveDrawing(true);
                break;
            case CREATE_BACKUP:
                mainWindow.createBackup();
                break;
            case RESTORE_BACKUP:
                mainWindow.restoreBackup();
                break;
            case EXPORT_PNG:
                mainWindow.exportPng();
                break;
            case CLOSE_APPLICATION:
                mainWindow.closeApplication();
                break;
            case DELETE_SELECTION:
                deleteSelection();
                break;
            case GROUP_SELECTION:
                groupSelection();
                break;
            case UNGROUP_SELECTION:
                ungroupSelection();
                break;
            case ROTATE_LEFT:
                rotateSelection(-ROTATION_STEP_DEGREES);
                break;
            case ROTATE_RIGHT:
                rotateSelection(ROTATION_STEP_DEGREES);
                break;
            case ZOOM_IN:
                canvasController.zoomIn();
                break;
            case ZOOM_OUT:
                canvasController.zoomOut();
                break;
            case RESET_ZOOM:
                canvasController.setZoom(DEFAULT_ZOOM);
                break;
            case APPLY_ZOOM:
                applyEnteredZoom();
                break;
            case CANCEL:
                canvasController.cancel();
                mainWindow.refreshProperties();
                break;
            case FIT_DRAWING:
                canvasController.fit(mainWindow.canvasWidth(), mainWindow.canvasHeight());
                break;
            case EXPORT_JSON:
                mainWindow.exportJson();
                break;
            case IMPORT_JSON:
                mainWindow.importJson();
                break;
            case DELETE_SAVED_DRAWING:
                mainWindow.deleteSavedDrawing();
                break;
            case ABOUT:
                mainWindow.showMessage("gRAFik v0.3\nInternship project, 2014/15");
                break;
            default:
                System.out.println("Unknown command: " + command);
        }
        mainWindow.refresh();
    }

    public void setStrokeWidth(int strokeWidth) {
        canvasController.setStrokeWidth(strokeWidth);
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement != null) {
            selectedElement.setStrokeWidth(strokeWidth);
        }
        mainWindow.markDirty();
    }

    public void setShapeRotationDegrees(int angleDegrees) {
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement instanceof ShapeElement) {
            ShapeElement shape = (ShapeElement) selectedElement;
            shape.rotateBy(angleDegrees - shape.rotationAngleDegrees);
            mainWindow.markDirty();
        }
    }

    public void resizeSelectedShape(Rectangle2D oldBounds, Rectangle2D newBounds) {
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement instanceof ShapeElement) {
            ((ShapeElement) selectedElement).resize(oldBounds, newBounds);
            mainWindow.markDirty();
        }
    }

    public void clearFillColor() {
        canvasController.setFillColor(null);
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement instanceof ShapeElement) {
            ((ShapeElement) selectedElement).fillColor = null;
            mainWindow.markDirty();
        }
    }

    private void chooseStrokeColor() {
        Color chosenColor = mainWindow.chooseColor("Choose stroke color", canvasController.getStrokeColor());
        if (chosenColor == null) {
            return;
        }

        canvasController.setStrokeColor(chosenColor);
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement != null) {
            selectedElement.setStrokeColor(chosenColor);
            mainWindow.markDirty();
        }
    }

    private void applyEnteredZoom() {
        try {
            canvasController.setZoom(Double.parseDouble(mainWindow.zoomText()));
        } catch (NumberFormatException ignored) {
        }
    }

    private void deleteSelection() {
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement != null) {
            canvasController.getDrawing().remove(selectedElement);
            canvasController.removeSelectedElement();
        }
    }

    private void groupSelection() {
        List<Element> selectedElements = canvasController.getSelectedElements();
        if (selectedElements.size() < 2) {
            mainWindow.showMessage("Select at least two shapes (Ctrl+click).");
            return;
        }

        Group group = groupElements(canvasController.getDrawing(), selectedElements);
        canvasController.selectGroup(group);
    }

    private Group groupElements(Drawing drawing, List<Element> selectedElements) {
        Group group = new Group();
        for (Element element : selectedElements) {
            drawing.remove(element);
            group.add(element);
        }
        drawing.add(group);
        return group;
    }

    private void ungroupSelection() {
        Element selectedElement = canvasController.getSelectedElement();
        if (!(selectedElement instanceof Group)) {
            mainWindow.showMessage("Select a group first.");
            return;
        }

        Drawing drawing = canvasController.getDrawing();
        Group group = (Group) selectedElement;
        drawing.remove(group);
        for (Element child : new ArrayList<>(group.getChildren())) {
            group.remove(child);
            drawing.add(child);
        }
        canvasController.clearSelection();
    }

    private void rotateSelection(double angleDegrees) {
        Element selectedElement = canvasController.getSelectedElement();
        if (selectedElement != null) {
            rotateElement(selectedElement, angleDegrees);
            mainWindow.markDirty();
            mainWindow.refreshProperties();
        }
    }

    private void rotateElement(Element element, double angleDegrees) {
        if (element instanceof Group) {
            for (Element child : ((Group) element).getChildren()) {
                rotateElement(child, angleDegrees);
            }
        } else {
            ((ShapeElement) element).rotateBy(angleDegrees);
        }
    }
}
