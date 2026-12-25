package rs.praksa.grafik.observer;

import rs.praksa.grafik.model.Drawing;

public interface DrawingListener {
    void drawingChanged(Drawing drawing);
}