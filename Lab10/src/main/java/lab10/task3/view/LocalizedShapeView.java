package lab10.task3.view;

import lab10.task2.model.Circle;
import lab10.task2.model.Rectangle;
import lab10.task2.model.Shape;
import lab10.task2.model.ShapeColor;
import lab10.task2.model.Triangle;
import lab10.task2.view.ShapeView;
import lab10.task3.i18n.Messages;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/* Представлення з локалізованим інтерфейсом: усі тексти беруться з ResourceBundle */
public class LocalizedShapeView implements ShapeView {
    private final Scanner scanner;
    private final PrintStream out;
    private final Messages messages;

    public LocalizedShapeView(Messages messages) {
        this(new Scanner(System.in), System.out, messages);
    }

    public LocalizedShapeView(Scanner scanner, PrintStream out, Messages messages) {
        this.scanner = scanner;
        this.out = out;
        this.messages = messages;
    }

    public Messages getMessages() {
        return messages;
    }

    public void setLocale(Locale locale) {
        messages.setLocale(locale);
    }

    // return введена команда або null, якщо введення закінчилось
    public String showMenuAndGetChoice() {
        out.println();
        for (String key : List.of("menu.title", "menu.show", "menu.areas", "menu.sortArea", "menu.sortColor",
                "menu.save", "menu.load", "menu.search", "menu.language", "menu.exit")) {
            out.println(messages.get(key));
        }
        out.print(messages.get("menu.prompt"));
        return readLine();
    }

    // показує список мов і повертає обрану або null, якщо вибір некоректний
    public Locale chooseLanguage(List<Locale> locales) {
        out.println("\n" + messages.get("language.title"));
        for (int i = 0; i < locales.size(); i++) {
            Locale locale = locales.get(i);
            String marker = locale.equals(messages.getLocale()) ? " *" : "";
            out.printf("%d. %s (%s)%s%n", i + 1, Messages.languageName(locale), locale.toLanguageTag(), marker);
        }
        out.print(messages.get("language.prompt"));
        String input = readLine();
        if (input == null) {
            return null;
        }
        try {
            int index = Integer.parseInt(input.trim()) - 1;
            if (index >= 0 && index < locales.size()) {
                return locales.get(index);
            }
        } catch (NumberFormatException ignored) {
            // обробляється нижче як некоректне введення
        }
        displayInvalidInputMessage();
        return null;
    }

    public void displayLanguageChanged() {
        out.println(messages.get("language.changed", Messages.languageName(messages.getLocale())));
    }

    public void displayShapes(Shape[] shapes) {
        if (shapes == null || shapes.length == 0) {
            out.println(messages.get("shapes.empty"));
            return;
        }
        for (int i = 0; i < shapes.length; i++) {
            out.printf("%2d. %s%n", i + 1, formatShape(shapes[i]));
        }
    }

    public String formatShape(Shape shape) {
        String color = colorName(shape.getShapeColor());
        String area = number(shape.calcArea());
        if (shape instanceof Rectangle r) {
            return messages.get("shape.rectangle", color, area, number(r.getWidth()), number(r.getHeight()));
        }
        if (shape instanceof Triangle t) {
            return messages.get("shape.triangle", color, area, number(t.getBase()), number(t.getHeight()));
        }
        if (shape instanceof Circle c) {
            return messages.get("shape.circle", color, area, number(c.getRadius()));
        }
        return shape.toString();
    }

    public String colorName(ShapeColor color) {
        return messages.get("color." + color.name());
    }

    // ключі area.Rectangle, area.Triangle, area.Circle — за простою назвою класу
    @Override
    public void displayAreaStatistics(Map<Class<? extends Shape>, Double> areasByType, double totalArea) {
        out.println("\n" + messages.get("area.title"));
        areasByType.forEach((type, area) ->
                out.println(messages.get("area." + type.getSimpleName(), number(area))));
        out.println(messages.get("area.total", number(totalArea)));
    }

    public void displaySortedByArea(Shape[] shapes) {
        out.println("\n" + messages.get("sorted.area"));
        displayShapes(shapes);
    }

    public void displaySortedByColor(Shape[] shapes) {
        out.println("\n" + messages.get("sorted.color"));
        displayShapes(shapes);
    }

    public String getSaveFilePathInput() {
        out.print(messages.get("prompt.save"));
        return readLine();
    }

    public String getLoadFilePathInput() {
        out.print(messages.get("prompt.load"));
        return readLine();
    }

    public void displaySaveResult(boolean success, String path) {
        out.println(messages.get(success ? "save.success" : "save.failure", path));
    }

    public void displayLoadResult(boolean success, String path) {
        out.println(messages.get(success ? "load.success" : "load.failure", path));
    }

    public void displayInvalidInputMessage() {
        out.println(messages.get("error.invalidInput"));
    }

    /* приймає і крапку, і кому як десятковий роздільник.
     повертає число або null, якщо введення закінчилось */
    public Double getSearchAreaInput() {
        while (true) {
            out.print(messages.get("prompt.searchArea"));
            String input = readLine();
            if (input == null) {
                return null;
            }
            try {
                return Double.parseDouble(input.trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                out.println(messages.get("error.number"));
            }
        }
    }

    public void displaySearchResults(Shape[] foundShapes) {
        out.println("\n" + messages.get("search.title"));
        if (foundShapes.length == 0) {
            out.println(messages.get("search.notFound"));
        } else {
            displayShapes(foundShapes);
        }
    }

    @Override
    public void displayGoodbye() {
        out.println(messages.get("app.goodbye"));
    }

    /* Число з двома знаками після коми у форматі поточної мови
    (15,50 для uk/de, 15.50 для en). */
    private String number(double value) {
        return String.format(messages.getLocale(), "%.2f", value);
    }

    private String readLine() {
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }
}