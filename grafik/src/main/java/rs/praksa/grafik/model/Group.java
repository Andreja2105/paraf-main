package rs.praksa.grafik.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Group extends Element implements ElementContainer {

    private static final long serialVersionUID = 1L;

    private final List<Element> children = new ArrayList<>();

    public void add(Element child) {
        child.setParent(this);
        children.add(child);
        changed();
    }

    public void remove(Element child) {
        if (children.remove(child)) {
            child.setParent(null);
            changed();
        }
    }
    @Override
    public String  getName(){
        return "Group";
    }
    @Override
    public List<Element> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void childChanged() {
        changed();
    }

    @Override
    public void draw(Graphics2D graphics) {
        for (Element child : children) {
            child.draw(graphics);
        }
    }

    @Override
    public boolean contains(double pointX, double pointY) {
        for (Element child : children) {
            if (child.contains(pointX, pointY)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void move(double deltaX, double deltaY) {
        for (Element child : children) {
            child.move(deltaX, deltaY);
        }
    }

    @Override
    public Rectangle2D getBounds() {
        Rectangle2D bounds = null;
        for (Element child : children) {
            if (bounds == null) {
                bounds = child.getBounds();
            } else {
                bounds = bounds.createUnion(child.getBounds());
            }
        }
        return bounds == null ? new Rectangle2D.Double() : bounds;
    }

    @Override
    public void setStrokeColor(Color strokeColor) {
        for (Element child : children) {
            child.setStrokeColor(strokeColor);
        }
    }

    @Override
    public void setStrokeWidth(int strokeWidth) {
        for (Element child : children) {
            child.setStrokeWidth(strokeWidth);
        }
    }

    @Override
    public int getStrokeWidth() {
        int maxStrokeWidth = 0;
        for (Element child : children) {
            maxStrokeWidth = Math.max(maxStrokeWidth, child.getStrokeWidth());
        }
        return maxStrokeWidth;
    }
}
