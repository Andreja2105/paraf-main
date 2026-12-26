package rs.praksa.grafik.model;

import java.util.List;

public interface WorkspaceNode {

    String getName();

    List<? extends WorkspaceNode> getChildren();

}