package lab10.task2.model;

public class Rectangle extends Shape {
    private static final long serialVersionUID = 1L;
    private final double height;
    private final double width;

    public Rectangle(ShapeColor shapeColor, double height, double width) {
        super(shapeColor);
        this.height = height;
        this.width = width;
    }

    public double getHeight() { return height; }
    public double getWidth() { return width; }

    @Override
    public double calcArea() {
        return width * height;
    }

    @Override
    public void draw() {
        System.out.println("Побудова прямокутника розмірністю: " + width + " X " + height);
    }

    // технічне представлення для логів, не для користувача
    @Override
    public String toString() {
        return "Rectangle{color=" + getShapeColor() + ", width=" + width + ", height=" + height + "}";
    }
}
