package lab10.task2.model;

public class Circle extends Shape {
    private static final long serialVersionUID = 1L;
    private final double radius;

    public Circle(ShapeColor shapeColor, double radius) {
        super(shapeColor);
        this.radius = radius;
    }

    public double getRadius() { return radius; }

    @Override
    public double calcArea() {
        return Math.PI * radius * radius;
    }

    @Override
    public void draw() {
        System.out.println("Побудова кола. Радіус: " + radius);
    }

    // технічне представлення для логів, не для користувача
    @Override
    public String toString() {
        return "Circle{color=" + getShapeColor() + ", radius=" + radius + "}";
    }
}
