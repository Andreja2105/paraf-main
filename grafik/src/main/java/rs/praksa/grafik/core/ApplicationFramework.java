package rs.praksa.grafik.core;

import rs.praksa.grafik.model.Drawing;
import rs.praksa.grafik.model.Workspace;

public final class ApplicationFramework {

    private static ApplicationFramework instance;
    private final Workspace workspace = new Workspace();    private Drawing drawing = new Drawing();

    private ApplicationFramework() {
        workspace.addDrawing(drawing);
    }

    public static ApplicationFramework getInstance() {
        if (instance == null) {
            instance = new ApplicationFramework();
        }
        return instance;
    }

    public Drawing getDrawing() {
        return drawing;
    }

    public void setDrawing(Drawing drawing) {
        this.drawing = drawing;
        if (!workspace.getDrawings().contains(drawing)) {
            workspace.addDrawing(drawing);
        }
    }

    public Workspace getWorkspace() {
        return workspace;
    }
}