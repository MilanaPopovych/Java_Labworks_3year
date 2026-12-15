package lab10.task2;

import lab10.task2.controller.ShapeController;
import lab10.task2.logging.LoggingConfigurator;
import lab10.task2.model.ShapeRepository;
import lab10.task2.view.ConsoleShapeView;

import java.io.IOException;
import java.util.logging.Logger;

public class ShapesLoggingApp {

    public static void main(String[] args) {
        configureLogging();
        try {
            new ShapeController(new ShapeRepository(12), new ConsoleShapeView()).run();
        } finally {
            LoggingConfigurator.shutdown();
        }
    }

    // налаштування і демонстрація логування до старту MVC-частини
    static void configureLogging() {
        try {
            Logger logger = LoggingConfigurator.configureDefault();
            System.out.println("Рівні логування: реєстратор = " + LoggingConfigurator.DEFAULT_LOGGER_LEVEL
                    + ", консоль = " + LoggingConfigurator.DEFAULT_CONSOLE_LEVEL
                    + ", файл = " + LoggingConfigurator.DEFAULT_FILE_LEVEL);
            System.out.println("Журнал: " + LoggingConfigurator.DEFAULT_LOG_FILE.toAbsolutePath());
            System.out.println("Демонстрація фільтрації (у консоль потраплять лише WARNING і SEVERE):");
            LoggingConfigurator.demonstrateLevels(logger);
        } catch (IOException e) {
            System.err.println("Не вдалося налаштувати логування у файл: " + e.getMessage());
        }
    }
}
