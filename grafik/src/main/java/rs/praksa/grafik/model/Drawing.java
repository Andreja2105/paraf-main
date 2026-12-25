package rs.praksa.grafik.model;

import rs.praksa.grafik.observer.DrawingListener;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Drawing implements ElementContainer, Serializable {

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

}
