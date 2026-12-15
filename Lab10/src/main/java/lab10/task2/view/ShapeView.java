package lab10.task2.view;

import lab10.task2.model.Shape;

import java.util.Map;

// представлення, з яким працює контролер; реалізації: ConsoleShapeView (10.2), LocalizedShapeView (10.3)
public interface ShapeView {

    // return введена команда або null, якщо введення закінчилось
    String showMenuAndGetChoice();

    void displayShapes(Shape[] shapes);

    void displayAreaStatistics(Map<Class<? extends Shape>, Double> areasByType, double totalArea);

    void displaySortedByArea(Shape[] shapes);

    void displaySortedByColor(Shape[] shapes);

    String getSaveFilePathInput();

    String getLoadFilePathInput();

    void displaySaveResult(boolean success, String path);

    void displayLoadResult(boolean success, String path);

    void displayInvalidInputMessage();

    // return введене число або null, якщо введення закінчилось
    Double getSearchAreaInput();

    void displaySearchResults(Shape[] foundShapes);

    void displayGoodbye();
}
