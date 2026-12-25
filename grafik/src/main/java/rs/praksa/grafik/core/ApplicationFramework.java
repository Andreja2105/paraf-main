package rs.praksa.grafik.core;

import rs.praksa.grafik.model.Drawing;

public final class ApplicationFramework {

    private static ApplicationFramework instance;

    private Drawing drawing = new Drawing();

    private ApplicationFramework() {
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
    }
}