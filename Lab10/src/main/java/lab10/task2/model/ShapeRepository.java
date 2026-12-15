package lab10.task2.model;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ShapeRepository {
    private static final Logger LOGGER = Logger.getLogger(ShapeRepository.class.getName());

    // типи фігур, для яких рахується статистика площ (у цьому порядку)
    public static final List<Class<? extends Shape>> SHAPE_TYPES =
            List.of(Rectangle.class, Triangle.class, Circle.class);

    private Shape[] shapes;

    // створює сховище з випадково згенерованими фігурами (не менше 10)
    public ShapeRepository(int size) {
        this(generateRandomShapes(Math.max(size, 10), new Random()));
    }

    public ShapeRepository(Shape[] shapes) {
        this.shapes = Arrays.copyOf(shapes, shapes.length);
        LOGGER.fine(() -> "Сховище створено, кількість фігур: " + this.shapes.length);
    }

    public Shape[] getShapes() {
        return Arrays.copyOf(shapes, shapes.length);
    }

    public void setShapes(Shape[] shapes) {
        if (shapes == null) {
            LOGGER.warning("Спроба встановити null-масив фігур — проігноровано");
            return;
        }
        this.shapes = Arrays.copyOf(shapes, shapes.length);
        LOGGER.info(() -> "Набір фігур замінено, нова кількість: " + shapes.length);
    }

    // пошук фігур, площа яких не менша за вказану
    public Shape[] searchByMinArea(double minArea) {
        Shape[] found = Arrays.stream(shapes)
                .filter(shape -> shape.calcArea() >= minArea)
                .toArray(Shape[]::new);
        LOGGER.fine(() -> String.format("Пошук за мінімальною площею %.2f: знайдено %d", minArea, found.length));
        return found;
    }

    public double calculateTotalArea() {
        return Arrays.stream(shapes).mapToDouble(Shape::calcArea).sum();
    }

    // сумарна площа для кожного типу з SHAPE_TYPES
    public Map<Class<? extends Shape>, Double> calculateAreasByType() {
        Map<Class<? extends Shape>, Double> areas = new LinkedHashMap<>();
        for (Class<? extends Shape> type : SHAPE_TYPES) {
            areas.put(type, 0.0);
        }
        for (Shape shape : shapes) {
            areas.merge(shape.getClass(), shape.calcArea(), Double::sum);
        }
        LOGGER.fine(() -> "Сумарні площі за типами: " + areas);
        return areas;
    }

    // відсортовані копії; порядок у сховищі не змінюється
    public Shape[] getSortedByArea() {
        LOGGER.fine("Сортування за площею");
        return sortedCopy(Comparator.comparingDouble(Shape::calcArea));
    }

    // за кольором у порядку ShapeColor, однаково для будь-якої мови інтерфейсу
    public Shape[] getSortedByColor() {
        LOGGER.fine("Сортування за кольором");
        return sortedCopy(Comparator.comparing(Shape::getShapeColor));
    }

    private Shape[] sortedCopy(Comparator<Shape> comparator) {
        Shape[] copy = getShapes();
        Arrays.sort(copy, comparator);
        return copy;
    }

    static Shape[] generateRandomShapes(int count, Random random) {
        Shape[] data = new Shape[count];
        ShapeColor[] colors = ShapeColor.values();
        for (int i = 0; i < count; i++) {
            ShapeColor color = colors[random.nextInt(colors.length)];
            data[i] = switch (random.nextInt(3)) {
                case 0 -> new Rectangle(color, 1.0 + random.nextInt(15), 1.0 + random.nextInt(15));
                case 1 -> new Triangle(color, 1.0 + random.nextInt(15), 1.0 + random.nextInt(15));
                default -> new Circle(color, 1.0 + random.nextInt(10));
            };
            int index = i;
            // FINER - нижче за рівень реєстратора (FINE), тому ці повідомлення відкидаються
            LOGGER.log(Level.FINER, () -> "Згенеровано фігуру #" + index + ": " + data[index]);
        }
        LOGGER.fine(() -> "Згенеровано випадкових фігур: " + count);
        return data;
    }
}
