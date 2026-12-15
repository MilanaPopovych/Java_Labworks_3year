package lab10.task3;

import lab10.task2.logging.LoggingConfigurator;
import lab10.task2.model.ShapeRepository;
import lab10.task3.controller.LocalizedShapeController;
import lab10.task3.i18n.Messages;
import lab10.task3.view.LocalizedShapeView;

import java.io.IOException;

public class LocalizedShapesApp {

    public static void main(String[] args) {
        try {
            LoggingConfigurator.configureDefault();
        } catch (IOException e) {
            System.err.println("Не вдалося налаштувати логування у файл: " + e.getMessage());
        }
        LocalizedShapeView view = new LocalizedShapeView(new Messages(Messages.UKRAINIAN));
        try {
            new LocalizedShapeController(new ShapeRepository(12), view).run();
        } finally {
            LoggingConfigurator.shutdown();
        }
    }
}
