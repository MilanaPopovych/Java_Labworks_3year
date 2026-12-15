package lab10.task2.model;

public class Triangle extends Shape {
    private static final long serialVersionUID = 1L;
    private final double base;
    private final double height;

    public Triangle(ShapeColor shapeColor, double base, double height) {
        super(shapeColor);
        this.base = base;
        this.height = height;
    }

    public double getBase() { return base; }
    public double getHeight() { return height; }

    @Override
    public double calcArea() {
        return 0.5 * base * height;
    }

    @Override
    public void draw() {
        System.out.println("Побудова трикутника. Основа: " + base + ", висота: " + height);
    }

    // технічне представлення для логів, не для користувача
    @Override
    public String toString() {
        return "Triangle{color=" + getShapeColor() + ", base=" + base + ", height=" + height + "}";
    }
}
