package rs.praksa.grafik.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Workspace {
    private final List<Drawing> drawings = new ArrayList<>();

    public void addDrawing(Drawing drawing) {
        drawings.add(drawing);
    }
    public void removeDrawing(Drawing drawing) {
        drawings.remove(drawing);
    }
    public List<Drawing> getDrawings() {
        return Collections.unmodifiableList(drawings);
    }

}
