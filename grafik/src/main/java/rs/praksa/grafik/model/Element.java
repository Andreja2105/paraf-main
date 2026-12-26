package rs.praksa.grafik.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.io.Serializable;

public abstract class Element implements Serializable, WorkspaceNode{

    private static final long serialVersionUID = 1L;

    private ElementContainer parent;

    ElementContainer getParent() {
        return parent;
    }

    void setParent(ElementContainer parent) {
        this.parent = parent;
    }

    protected void changed() {
        if (parent != null) {
            parent.childChanged();
        }
    }

    public abstract void draw(Graphics2D graphics);

    public abstract boolean contains(double pointX, double pointY);

    public abstract void move(double deltaX, double deltaY);

    public abstract Rectangle2D getBounds();

    public abstract void setStrokeColor(Color strokeColor);

    public abstract void setStrokeWidth(int strokeWidth);

    public abstract int getStrokeWidth();
}
