package rs.praksa.grafik.model;

import rs.praksa.grafik.observer.DrawingListener;

import javax.lang.model.util.Elements;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Drawing implements ElementContainer, Serializable, WorkspaceNode {

    private int id = -1;
    private String name = "Untitled";
    private boolean dirty = false;

    private static final long serialVersionUID = 1L;

    private final List<Element> elements = new ArrayList<>();
    private transient List<DrawingListener> drawingListeners;

    public void add(Element element) {
        element.setParent(this);
        elements.add(element);
        notifyDrawingChanged();
    }

    public void remove(Element element) {
        if (elements.remove(element)) {
            element.setParent(null);
            notifyDrawingChanged();
        }
    }

    public List<Element> getElements() {
        return Collections.unmodifiableList(elements);
    }

    public void addListener(DrawingListener listener) {
        getOrCreateListeners().add(listener);
    }

    void removeListener(DrawingListener listener) {
        getOrCreateListeners().remove(listener);
    }

    @Override
    public void childChanged() {
        notifyDrawingChanged();
    }

    private void notifyDrawingChanged() {
        for (DrawingListener listener : new ArrayList<>(getOrCreateListeners())) {
            listener.drawingChanged(this);
        }
    }

    private List<DrawingListener> getOrCreateListeners() {
        if (drawingListeners == null) {
            drawingListeners = new ArrayList<>();
        }
        return drawingListeners;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    @Override
    public List<Element> getChildren() {
        return getElements();
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public List<DrawingListener> getDrawingListeners() {
        return drawingListeners;
    }

    public void setDrawingListeners(List<DrawingListener> drawingListeners) {
        this.drawingListeners = drawingListeners;
    }
}
