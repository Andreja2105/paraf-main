package rs.praksa.grafik.model;

import javax.naming.Name;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Workspace implements WorkspaceNode{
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
    @Override
    public String getName(){
        return "Workspace";
    }
    @Override
    public List<Drawing> getChildren(){
        return getDrawings();
    }

}
