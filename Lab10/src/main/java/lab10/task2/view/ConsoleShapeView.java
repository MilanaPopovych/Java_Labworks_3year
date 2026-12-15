package lab10.task2.view;

import lab10.task2.model.Circle;
import lab10.task2.model.Rectangle;
import lab10.task2.model.Shape;
import lab10.task2.model.ShapeColor;
import lab10.task2.model.Triangle;

import java.io.PrintStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Scanner;

// консольне представлення українською (завдання 10.2)
public class ConsoleShapeView implements ShapeView {
    private static final Map<ShapeColor, String> COLOR_NAMES = new EnumMap<>(Map.of(
            ShapeColor.RED, "Червоний",
            ShapeColor.BLUE, "Синій",
            ShapeColor.GREEN, "Зелений",
            ShapeColor.YELLOW, "Жовтий",
            ShapeColor.WHITE, "Білий",
            ShapeColor.BLACK, "Чорний"));

    private static final Map<Class<? extends Shape>, String> AREA_LABELS = Map.of(
            Rectangle.class, "прямокутників",
            Triangle.class, "трикутників",
            Circle.class, "кіл");

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleShapeView() {
        this(new Scanner(System.in), System.out);
    }

    public ConsoleShapeView(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    @Override
    public String showMenuAndGetChoice() {
        out.println("\n[****** МЕНЮ ******]");
        out.println("1. Показати поточні фігури");
        out.println("2. Обчислити сумарні площі");
        out.println("3. Сортувати за площею");
        out.println("4. Сортувати за кольором");
        out.println("5. Зберегти фігури у файл");
        out.println("6. Завантажити фігури з файлу");
        out.println("7. Пошук фігур за мінімальною площею");
        out.println("0. Вихід");
        out.print("Оберіть команду: ");
        return readLine();
    }

    @Override
    public void displayShapes(Shape[] shapes) {
        if (shapes == null || shapes.length == 0) {
            out.println("Список фігур порожній або відсутній.");
            return;
        }
        for (int i = 0; i < shapes.length; i++) {
            out.printf("%2d. %s%n", i + 1, formatShape(shapes[i]));
        }
    }

    public String formatShape(Shape shape) {
        String common = "колір фігури -- [" + COLOR_NAMES.get(shape.getShapeColor()) + "], площа -- "
                + String.format("%.2f", shape.calcArea());
        if (shape instanceof Rectangle r) {
            return "Прямокутник: " + common + ", ширина: " + r.getWidth() + ", висота: " + r.getHeight();
        }
        if (shape instanceof Triangle t) {
            return "Трикутник: " + common + ", основа: " + t.getBase() + ", висота: " + t.getHeight();
        }
        if (shape instanceof Circle c) {
            return "Коло: " + common + ", радіус: " + c.getRadius();
        }
        return "Фігура: " + common;
    }

    @Override
    public void displayAreaStatistics(Map<Class<? extends Shape>, Double> areasByType, double totalArea) {
        out.println("\n**** Результати обчислення площ ****");
        areasByType.forEach((type, area) -> out.printf("Сумарна площа %s: %.2f%n",
                AREA_LABELS.getOrDefault(type, type.getSimpleName()), area));
        out.printf("Сумарна площа всіх фігур: %.2f%n", totalArea);
    }

    @Override
    public void displaySortedByArea(Shape[] shapes) {
        out.println("\nВпорядкування за збільшенням площі (Comparator):");
        displayShapes(shapes);
    }

    @Override
    public void displaySortedByColor(Shape[] shapes) {
        out.println("\nВпорядкування за кольором (Comparator):");
        displayShapes(shapes);
    }

    @Override
    public String getSaveFilePathInput() {
        out.print("Введіть шлях/ім'я файлу для збереження: ");
        return readLine();
    }

    @Override
    public String getLoadFilePathInput() {
        out.print("Введіть шлях/ім'я файлу для зчитування: ");
        return readLine();
    }

    @Override
    public void displaySaveResult(boolean success, String path) {
        out.println(success ? "Масив фігур збережено у файл: " + path
                : "Не вдалося зберегти фігури у файл: " + path);
    }

    @Override
    public void displayLoadResult(boolean success, String path) {
        out.println(success ? "Масив фігур завантажено з файлу: " + path
                : "Не вдалося завантажити фігури з файлу: " + path);
    }

    @Override
    public void displayInvalidInputMessage() {
        out.println("Некоректне введення, спробуйте ще раз.");
    }

    @Override
    public Double getSearchAreaInput() {
        while (true) {
            out.print("Введіть мінімальну площу для пошуку: ");
            String input = readLine();
            if (input == null) {
                return null;
            }
            try {
                return Double.parseDouble(input.trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                out.println("Помилка! Будь ласка, введіть коректне число (наприклад: 15.5 або 20).");
            }
        }
    }

    @Override
    public void displaySearchResults(Shape[] foundShapes) {
        out.println("\n**** Результати пошуку ****");
        if (foundShapes.length == 0) {
            out.println("Фігур із заданими критеріями не знайдено.");
        } else {
            displayShapes(foundShapes);
        }
    }

    @Override
    public void displayGoodbye() {
        out.println("До побачення!");
    }

    private String readLine() {
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }
}