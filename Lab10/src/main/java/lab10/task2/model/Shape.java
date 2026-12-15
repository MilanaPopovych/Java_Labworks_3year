package lab10.task2.model;

import java.io.Serializable;

public abstract class Shape implements Drawable, Serializable {
    private static final long serialVersionUID = 1L;
    private final ShapeColor shapeColor;

    protected Shape(ShapeColor shapeColor) {
        this.shapeColor = shapeColor;
    }

    public ShapeColor getShapeColor() {
        return shapeColor;
    }

    public abstract double calcArea();
}
