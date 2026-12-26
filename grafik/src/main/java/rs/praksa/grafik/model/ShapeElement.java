package rs.praksa.grafik.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class ShapeElement extends Element {

    private static final int RECTANGLE_TYPE = 1;
    private static final int ELLIPSE_TYPE = 2;
    private static final int LINE_TYPE = 3;
    private static final int POLYGON_TYPE = 4;
    private static final double LINE_HIT_TOLERANCE = 5;

    public int shapeType;
    public double originX;
    public double originY;

    /** The shape width or the x-coordinate of a line's endpoint. */
    public double widthOrEndX;

    /** The shape height or the y-coordinate of a line's endpoint. */
    public double heightOrEndY;

    public Color strokeColor = Color.BLACK;
    public Color fillColor;
    public int strokeWidth = 1;
    public double rotationAngleDegrees = 0;
    public double[] vertexXCoordinates;
    public double[] vertexYCoordinates;

    @Override
    public String getName(){
        switch (shapeType) {
            case RECTANGLE_TYPE:
                return "Rectangle";
            case ELLIPSE_TYPE:
                return "Ellipse";
            case LINE_TYPE:
                return "Line";
            case POLYGON_TYPE:
                return "Polygon";
            default:
                return "Unknown";
        }
    }
    @Override
    public List<Element> getChildren(){
        return List.of();
    }
    @Override
    public void draw(Graphics2D graphics) {
        AffineTransform originalTransform = graphics.getTransform();
        if (rotationAngleDegrees != 0) {
            Rectangle2D bounds = getBounds();
            graphics.rotate(Math.toRadians(rotationAngleDegrees), bounds.getCenterX(), bounds.getCenterY());
        }

        graphics.setStroke(new BasicStroke(strokeWidth));
        if (shapeType == RECTANGLE_TYPE) {
            if (fillColor != null) {
                graphics.setColor(fillColor);
                graphics.fill(new Rectangle2D.Double(originX, originY, widthOrEndX, heightOrEndY));
            }
            graphics.setColor(strokeColor);
            graphics.draw(new Rectangle2D.Double(originX, originY, widthOrEndX, heightOrEndY));
        } else if (shapeType == ELLIPSE_TYPE) {
            if (fillColor != null) {
                graphics.setColor(fillColor);
                graphics.fill(new Ellipse2D.Double(originX, originY, widthOrEndX, heightOrEndY));
            }
            graphics.setColor(strokeColor);
            graphics.draw(new Ellipse2D.Double(originX, originY, widthOrEndX, heightOrEndY));
        } else if (shapeType == LINE_TYPE) {
            graphics.setColor(strokeColor);
            graphics.draw(new Line2D.Double(originX, originY, widthOrEndX, heightOrEndY));
        } else if (shapeType == POLYGON_TYPE) {
            Path2D polygonPath = createPolygonPath();
            if (fillColor != null) {
                graphics.setColor(fillColor);
                graphics.fill(polygonPath);
            }
            graphics.setColor(strokeColor);
            graphics.draw(polygonPath);
        }
        graphics.setTransform(originalTransform);
    }

    Path2D createPolygonPath() {
        Path2D path = new Path2D.Double();
        path.moveTo(vertexXCoordinates[0], vertexYCoordinates[0]);
        for (int i = 1; i < vertexXCoordinates.length; i++) {
            path.lineTo(vertexXCoordinates[i], vertexYCoordinates[i]);
        }
        path.closePath();
        return path;
    }

    public void rotateBy(double angleDegrees) {
        rotationAngleDegrees = (rotationAngleDegrees + angleDegrees) % 360;
        changed();
    }

    /** Maps the shape from its old bounds into the new bounds. */
    public void resize(Rectangle2D oldBounds, Rectangle2D newBounds) {
        double scaleX = oldBounds.getWidth() == 0 ? 1 : newBounds.getWidth() / oldBounds.getWidth();
        double scaleY = oldBounds.getHeight() == 0 ? 1 : newBounds.getHeight() / oldBounds.getHeight();
        if (shapeType == RECTANGLE_TYPE || shapeType == ELLIPSE_TYPE) {
            originX = newBounds.getX();
            originY = newBounds.getY();
            widthOrEndX = newBounds.getWidth();
            heightOrEndY = newBounds.getHeight();
        } else if (shapeType == LINE_TYPE) {
            originX = newBounds.getX() + (originX - oldBounds.getX()) * scaleX;
            originY = newBounds.getY() + (originY - oldBounds.getY()) * scaleY;
            widthOrEndX = newBounds.getX() + (widthOrEndX - oldBounds.getX()) * scaleX;
            heightOrEndY = newBounds.getY() + (heightOrEndY - oldBounds.getY()) * scaleY;
        } else if (shapeType == POLYGON_TYPE) {
            for (int i = 0; i < vertexXCoordinates.length; i++) {
                vertexXCoordinates[i] = newBounds.getX() + (vertexXCoordinates[i] - oldBounds.getX()) * scaleX;
                vertexYCoordinates[i] = newBounds.getY() + (vertexYCoordinates[i] - oldBounds.getY()) * scaleY;
            }
        }
        changed();
    }

    public ShapeElement copy() {
        ShapeElement copy = new ShapeElement();
        copy.shapeType = shapeType;
        copy.originX = originX;
        copy.originY = originY;
        copy.widthOrEndX = widthOrEndX;
        copy.heightOrEndY = heightOrEndY;
        copy.strokeColor = strokeColor;
        copy.fillColor = fillColor;
        copy.strokeWidth = strokeWidth;
        copy.rotationAngleDegrees = rotationAngleDegrees;
        if (vertexXCoordinates != null) {
            copy.vertexXCoordinates = vertexXCoordinates.clone();
            copy.vertexYCoordinates = vertexYCoordinates.clone();
        }
        return copy;
    }

    /** Restores the position, dimensions, rotation and polygon vertices from a snapshot. */
    public void restoreGeometryFrom(ShapeElement snapshot) {
        originX = snapshot.originX;
        originY = snapshot.originY;
        widthOrEndX = snapshot.widthOrEndX;
        heightOrEndY = snapshot.heightOrEndY;
        rotationAngleDegrees = snapshot.rotationAngleDegrees;
        if (snapshot.vertexXCoordinates != null) {
            vertexXCoordinates = snapshot.vertexXCoordinates.clone();
            vertexYCoordinates = snapshot.vertexYCoordinates.clone();
        }
        changed();
    }

    @Override
    public boolean contains(double pointX, double pointY) {
        if (rotationAngleDegrees != 0) {
            Rectangle2D bounds = getBounds();
            double[] point = { pointX, pointY };
            AffineTransform.getRotateInstance(
                    -Math.toRadians(rotationAngleDegrees), bounds.getCenterX(), bounds.getCenterY()
            ).transform(point, 0, point, 0, 1);
            pointX = point[0];
            pointY = point[1];
        }

        switch (shapeType) {
            case RECTANGLE_TYPE:
                return pointX >= originX && pointX <= originX + widthOrEndX
                        && pointY >= originY && pointY <= originY + heightOrEndY;
            case ELLIPSE_TYPE:
                return new Ellipse2D.Double(originX, originY, widthOrEndX, heightOrEndY).contains(pointX, pointY);
            case LINE_TYPE:
                return Line2D.ptSegDist(originX, originY, widthOrEndX, heightOrEndY, pointX, pointY)
                        < LINE_HIT_TOLERANCE;
            case POLYGON_TYPE:
                return createPolygonPath().contains(pointX, pointY);
        }
        return false;
    }

    @Override
    public void move(double deltaX, double deltaY) {
        originX += deltaX;
        originY += deltaY;
        if (shapeType == LINE_TYPE) {
            widthOrEndX += deltaX;
            heightOrEndY += deltaY;
        }
        if (shapeType == POLYGON_TYPE) {
            for (int i = 0; i < vertexXCoordinates.length; i++) {
                vertexXCoordinates[i] += deltaX;
                vertexYCoordinates[i] += deltaY;
            }
        }
        changed();
    }

    @Override
    public void setStrokeColor(Color color) {
        strokeColor = color;
        changed();
    }

    @Override
    public void setStrokeWidth(int newStrokeWidth) {
        if (strokeWidth != newStrokeWidth) {
            strokeWidth = newStrokeWidth;
            changed();
        }
    }

    @Override
    public int getStrokeWidth() {
        return strokeWidth;
    }

    @Override
    public Rectangle2D getBounds() {
        if (shapeType == POLYGON_TYPE) {
            return createPolygonPath().getBounds2D();
        }
        if (shapeType == LINE_TYPE) {
            return new Rectangle2D.Double(
                    Math.min(originX, widthOrEndX),
                    Math.min(originY, heightOrEndY),
                    Math.abs(widthOrEndX - originX),
                    Math.abs(heightOrEndY - originY)
            );
        }
        return new Rectangle2D.Double(originX, originY, widthOrEndX, heightOrEndY);
    }
}
