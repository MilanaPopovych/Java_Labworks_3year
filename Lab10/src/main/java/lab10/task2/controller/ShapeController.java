package lab10.task2.controller;

import lab10.task2.file.FileManager;
import lab10.task2.model.Shape;
import lab10.task2.model.ShapeRepository;
import lab10.task2.view.ShapeView;

import java.util.logging.Logger;

// працює з будь-якою реалізацією ShapeView; нові команди додаються у підкласі через handleCommand
public class ShapeController {
    private static final Logger LOGGER = Logger.getLogger(ShapeController.class.getName());

    private final ShapeRepository repository;
    private final ShapeView view;
    private final FileManager fileManager;

    public ShapeController(ShapeRepository repository, ShapeView view) {
        this(repository, view, new FileManager());
    }

    public ShapeController(ShapeRepository repository, ShapeView view, FileManager fileManager) {
        this.repository = repository;
        this.view = view;
        this.fileManager = fileManager;
    }

    public void run() {
        LOGGER.info("Програму керування фігурами запущено");
        boolean running = true;
        while (running) {
            String choice = view.showMenuAndGetChoice();
            if (choice == null) {
                LOGGER.warning("Потік введення закрито — завершення роботи");
                break;
            }
            choice = choice.trim();
            LOGGER.fine("Обрано команду: " + choice);
            if ("0".equals(choice)) {
                running = false;
            } else if (!handleCommand(choice)) {
                LOGGER.warning("Некоректна команда меню: '" + choice + "'");
                view.displayInvalidInputMessage();
            }
        }
        view.displayGoodbye();
        LOGGER.info("Програму керування фігурами завершено");
    }

    // return false, якщо команда невідома
    protected boolean handleCommand(String choice) {
        switch (choice) {
            case "1" -> view.displayShapes(repository.getShapes());
            case "2" -> view.displayAreaStatistics(repository.calculateAreasByType(), repository.calculateTotalArea());
            case "3" -> view.displaySortedByArea(repository.getSortedByArea());
            case "4" -> view.displaySortedByColor(repository.getSortedByColor());
            case "5" -> save();
            case "6" -> load();
            case "7" -> search();
            default -> {
                return false;
            }
        }
        return true;
    }

    private void save() {
        String path = view.getSaveFilePathInput();
        if (path == null || path.isBlank()) {
            LOGGER.warning("Не вказано шлях до файлу для збереження");
            view.displayInvalidInputMessage();
            return;
        }
        view.displaySaveResult(fileManager.saveShapesToFile(path.trim(), repository.getShapes()), path.trim());
    }

    private void load() {
        String path = view.getLoadFilePathInput();
        if (path == null || path.isBlank()) {
            LOGGER.warning("Не вказано шлях до файлу для зчитування");
            view.displayInvalidInputMessage();
            return;
        }
        Shape[] loaded = fileManager.loadShapesFromFile(path.trim());
        if (loaded != null) {
            repository.setShapes(loaded);
        }
        view.displayLoadResult(loaded != null, path.trim());
    }

    private void search() {
        Double minArea = view.getSearchAreaInput();
        if (minArea == null) {
            return;
        }
        view.displaySearchResults(repository.searchByMinArea(minArea));
    }
}
