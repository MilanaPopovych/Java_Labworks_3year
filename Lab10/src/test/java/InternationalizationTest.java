import lab10.task2.model.Circle;
import lab10.task2.model.Rectangle;
import lab10.task2.model.Shape;
import lab10.task2.model.ShapeColor;
import lab10.task2.model.ShapeRepository;
import lab10.task2.model.Triangle;
import lab10.task3.controller.LocalizedShapeController;
import lab10.task3.i18n.Messages;
import lab10.task3.view.LocalizedShapeView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Scanner;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InternationalizationTest {

    private static Shape[] sample() {
        return new Shape[]{
                new Rectangle(ShapeColor.RED, 2, 3),
                new Triangle(ShapeColor.WHITE, 4, 5),
                new Circle(ShapeColor.GREEN, 1.5)
        };
    }

    @ParameterizedTest
    @ValueSource(strings = {"uk", "en", "de"})
    void everyLanguageHasTheSameKeysAsBaseBundle(String tag) {
        Set<String> baseKeys = ResourceBundle.getBundle(Messages.BUNDLE_BASE_NAME, Locale.ROOT).keySet();
        ResourceBundle bundle = Messages.loadBundle(Locale.forLanguageTag(tag));
        assertEquals(Locale.forLanguageTag(tag), bundle.getLocale(), "має існувати окремий файл для " + tag);
        assertEquals(baseKeys, bundle.keySet());
    }

    @Test
    void bundlesAreLoadedFromLocationFolder() {
        assertNotNull(getClass().getClassLoader().getResource("location/messages_uk.properties"));
        assertNotNull(getClass().getClassLoader().getResource("location/messages_de.properties"));
    }

    @Test
    void translatesMenuItems() {
        assertEquals("8. Вибір мови", new Messages(Messages.UKRAINIAN).get("menu.language"));
        assertEquals("8. Choose language", new Messages(Locale.ENGLISH).get("menu.language"));
        assertEquals("8. Sprache wählen", new Messages(Locale.GERMAN).get("menu.language"));
    }

    @Test
    void unsupportedLanguageFallsBackToBaseBundleNotSystemLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMAN);
            assertEquals("8. Choose language", new Messages(Locale.FRENCH).get("menu.language"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void formatsArgumentsAndReportsMissingKeys() {
        Messages messages = new Messages(Messages.UKRAINIAN);
        assertEquals("Мова інтерфейсу: X", messages.get("language.changed", "X"));
        assertEquals("Введіть шлях/ім'я файлу для збереження: ", messages.get("prompt.save"));
        assertEquals("!no.such.key!", messages.get("no.such.key"));
    }

    @Test
    void shapesAndNumbersAreLocalized() {
        Shape rect = new Rectangle(ShapeColor.RED, 2, 3.5);
        Messages messages = new Messages(Locale.ENGLISH);
        LocalizedShapeView view = new LocalizedShapeView(new Scanner(""), System.out, messages);

        assertEquals("Rectangle: colour [Red], area 7.00, width 3.50, height 2.00", view.formatShape(rect));
        view.setLocale(Locale.GERMAN);
        assertEquals("Rechteck: Farbe [Rot], Fläche 7,00, Breite 3,50, Höhe 2,00", view.formatShape(rect));
        view.setLocale(Messages.UKRAINIAN);
        assertEquals("Прямокутник: колір [Червоний], площа 7,00, ширина 3,50, висота 2,00", view.formatShape(rect));
    }

    @Test
    void languageMenuItemSwitchesInterface() {
        // 1 — список українською; 8 → 2 (English); 1 — список англійською; 8 → 3 (Deutsch); 2 — площі; 0 — вихід
        String input = String.join("\n", "1", "8", "2", "1", "8", "3", "2", "0") + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        LocalizedShapeView view = new LocalizedShapeView(new Scanner(input),
                new PrintStream(buffer, true, StandardCharsets.UTF_8), new Messages(Messages.UKRAINIAN));
        new LocalizedShapeController(new ShapeRepository(sample()), view).run();
        String output = buffer.toString(StandardCharsets.UTF_8);

        assertTrue(output.contains("[****** МЕНЮ ******]"), output);
        assertTrue(output.contains("8. Вибір мови"), output);
        assertTrue(output.contains("Трикутник: колір [Білий]"), output);
        assertTrue(output.contains("1. Українська (uk) *"), output);
        assertTrue(output.contains("Interface language: English"), output);
        assertTrue(output.contains("[****** MENU ******]"), output);
        assertTrue(output.contains("Triangle: colour [White]"), output);
        assertTrue(output.contains("Sprache der Oberfläche: Deutsch"), output);
        assertTrue(output.contains("Gesamtfläche der Dreiecke: 10,00"), output);
        assertTrue(output.contains("Auf Wiedersehen!"), output); // прощання виводить View поточною мовою
        assertEquals(Locale.GERMAN, view.getMessages().getLocale());
    }

    @Test
    void sortingByColorDoesNotDependOnLanguage() {
        // модель сортує за ShapeColor, тому порядок однаковий для всіх мов
        String input = String.join("\n", "4", "8", "3", "4", "0") + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        LocalizedShapeView view = new LocalizedShapeView(new Scanner(input),
                new PrintStream(buffer, true, StandardCharsets.UTF_8), new Messages(Locale.ENGLISH));
        new LocalizedShapeController(new ShapeRepository(sample()), view).run();
        String output = buffer.toString(StandardCharsets.UTF_8);

        String en = output.substring(output.indexOf("Sorted by colour"));
        String de = output.substring(output.indexOf("Nach Farbe sortiert"));
        assertTrue(en.indexOf("[Red]") < en.indexOf("[Green]") && en.indexOf("[Green]") < en.indexOf("[White]"), en);
        assertTrue(de.indexOf("[Rot]") < de.indexOf("[Grün]") && de.indexOf("[Grün]") < de.indexOf("[Weiß]"), de);
    }

    @Test
    void invalidLanguageChoiceKeepsCurrentLanguage() {
        String input = String.join("\n", "8", "7", "8", "abc", "0") + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        LocalizedShapeView view = new LocalizedShapeView(new Scanner(input),
                new PrintStream(buffer, true, StandardCharsets.UTF_8), new Messages(Locale.ENGLISH));
        new LocalizedShapeController(new ShapeRepository(sample()), view).run();

        assertEquals(Locale.ENGLISH, view.getMessages().getLocale());
        String output = buffer.toString(StandardCharsets.UTF_8);
        assertEquals(2, output.split("Invalid input, please try again.", -1).length - 1, output);
    }

    @Test
    void searchAcceptsCommaAsDecimalSeparator() {
        String input = String.join("\n", "7", "6,5", "0") + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        LocalizedShapeView view = new LocalizedShapeView(new Scanner(input),
                new PrintStream(buffer, true, StandardCharsets.UTF_8), new Messages(Messages.UKRAINIAN));
        new LocalizedShapeController(new ShapeRepository(sample()), view).run();

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("--- Результати пошуку ---"), output);
        assertTrue(output.contains("Коло: колір [Зелений], площа 7,07"), output);
        assertFalse(output.contains("Прямокутник: колір"), output); // площа 6 < 6,5
    }
}
