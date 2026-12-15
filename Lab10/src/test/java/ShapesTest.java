import lab10.task2.controller.ShapeController;
import lab10.task2.file.FileManager;
import lab10.task2.model.Circle;
import lab10.task2.model.Rectangle;
import lab10.task2.model.Shape;
import lab10.task2.model.ShapeColor;
import lab10.task2.model.ShapeRepository;
import lab10.task2.model.Triangle;
import lab10.task2.view.ConsoleShapeView;
import lab10.task2.view.ShapeView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class ShapesTest {

    @TempDir
    Path tempDir;

    private static Shape[] sample() {
        return new Shape[]{
                new Rectangle(ShapeColor.RED, 2, 3),     // 6
                new Triangle(ShapeColor.BLUE, 4, 5),     // 10
                new Circle(ShapeColor.GREEN, 1),         // π
                new Rectangle(ShapeColor.BLACK, 10, 1)   // 10
        };
    }

    @Test
    void calculatesAreas() {
        ShapeRepository repo = new ShapeRepository(sample());
        Map<Class<? extends Shape>, Double> areas = repo.calculateAreasByType();
        assertEquals(ShapeRepository.SHAPE_TYPES, List.copyOf(areas.keySet()));
        assertEquals(16, areas.get(Rectangle.class), 1e-9);
        assertEquals(10, areas.get(Triangle.class), 1e-9);
        assertEquals(Math.PI, areas.get(Circle.class), 1e-9);
        assertEquals(26 + Math.PI, repo.calculateTotalArea(), 1e-9);
    }

    @Test
    void sortsAndSearches() {
        ShapeRepository repo = new ShapeRepository(sample());
        Shape[] sorted = repo.getSortedByArea();
        for (int i = 1; i < sorted.length; i++) {
            assertTrue(sorted[i - 1].calcArea() <= sorted[i].calcArea());
        }
        assertEquals(3, repo.searchByMinArea(6).length);
        assertEquals(0, repo.searchByMinArea(100).length);

        Shape[] byColor = repo.getSortedByColor(); // порядок ShapeColor: RED, BLUE, GREEN, BLACK
        assertEquals(ShapeColor.RED, byColor[0].getShapeColor());
        assertEquals(ShapeColor.BLACK, byColor[3].getShapeColor());

        // сортування повертає копію і не змінює модель
        assertEquals(ShapeColor.RED, repo.getShapes()[0].getShapeColor());
        assertEquals(ShapeColor.BLUE, repo.getShapes()[1].getShapeColor());
    }

    @Test
    void randomRepositoryHasAtLeastTenShapes() {
        assertEquals(10, new ShapeRepository(3).getShapes().length);
        assertEquals(12, new ShapeRepository(12).getShapes().length);
    }

    @Test
    void saveAndLoadRoundTrip() {
        String path = tempDir.resolve("shapes.dat").toString();
        FileManager fileManager = new FileManager();
        assertTrue(fileManager.saveShapesToFile(path, sample()));
        Shape[] loaded = fileManager.loadShapesFromFile(path);
        assertNotNull(loaded);
        assertEquals(4, loaded.length);
        assertEquals(sample()[1].toString(), loaded[1].toString());
    }

    @Test
    void loadReturnsNullForMissingOrWrongFile() throws Exception {
        FileManager fileManager = new FileManager();
        assertNull(fileManager.loadShapesFromFile(tempDir.resolve("missing.dat").toString()));

        Path wrong = tempDir.resolve("wrong.dat");
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(wrong))) {
            oos.writeObject("не масив фігур");
        }
        assertNull(fileManager.loadShapesFromFile(wrong.toString()));
        assertFalse(fileManager.saveShapesToFile(tempDir.resolve("no/such/dir/x.dat").toString(), sample()));
    }

    @Test
    void controllerProcessesMenuCommands() {
        String file = tempDir.resolve("menu.dat").toString();
        String input = String.join("\n", "2", "9", "7", "abc", "6", "5", file, "6", file, "0") + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ShapeView view = new ConsoleShapeView(new Scanner(input), new PrintStream(buffer, true, StandardCharsets.UTF_8));
        new ShapeController(new ShapeRepository(sample()), view).run();

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Сумарна площа трикутників:"), output);
        assertTrue(output.contains("Некоректне введення"), output);
        assertTrue(output.contains("Помилка! Будь ласка, введіть коректне число"), output);
        assertTrue(output.contains("Масив фігур збережено у файл: " + file), output);
        assertTrue(output.contains("Масив фігур завантажено з файлу: " + file), output);
        assertTrue(output.contains("До побачення!"), output);
    }

    @Test
    void modelHasNoUserFacingText() {
        // текст для користувача формує лише представлення
        Shape rect = new Rectangle(ShapeColor.RED, 2, 3);
        assertFalse(rect.toString().contains("Прямокутник"));
        assertEquals("Прямокутник: колір фігури -- [Червоний], площа -- " + String.format("%.2f", 6.0)
                + ", ширина: 3.0, висота: 2.0", new ConsoleShapeView().formatShape(rect));
    }

    @Test
    void controllerUsesInjectedFileManager() {
        // підміна файлового шару: контролер не прив'язаний до статичних викликів
        FileManager fake = new FileManager() {
            @Override
            public boolean saveShapesToFile(String filePath, Shape[] shapes) {
                return false;
            }
        };
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ShapeView view = new ConsoleShapeView(new Scanner("5\nx.dat\n0\n"), new PrintStream(buffer, true, StandardCharsets.UTF_8));
        new ShapeController(new ShapeRepository(sample()), view, fake).run();
        assertTrue(buffer.toString(StandardCharsets.UTF_8).contains("Не вдалося зберегти фігури у файл: x.dat"));
    }

    @Test
    void controllerStopsWhenInputEnds() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ShapeView view = new ConsoleShapeView(new Scanner("1\n"), new PrintStream(buffer, true, StandardCharsets.UTF_8));
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(5),
                () -> new ShapeController(new ShapeRepository(sample()), view).run());
        assertTrue(buffer.toString(StandardCharsets.UTF_8).contains("Прямокутник"));
    }
}
