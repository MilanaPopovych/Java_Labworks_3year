package lab10.task3.controller;

import lab10.task2.controller.ShapeController;
import lab10.task2.file.FileManager;
import lab10.task2.model.ShapeRepository;
import lab10.task3.i18n.Messages;
import lab10.task3.view.LocalizedShapeView;

import java.util.Locale;
import java.util.logging.Logger;

// контролер 10.2 з доданим пунктом вибору мови в меню
public class LocalizedShapeController extends ShapeController {
    private static final Logger LOGGER = Logger.getLogger(LocalizedShapeController.class.getName());

    private final LocalizedShapeView view;

    public LocalizedShapeController(ShapeRepository repository, LocalizedShapeView view) {
        this(repository, view, new FileManager());
    }

    public LocalizedShapeController(ShapeRepository repository, LocalizedShapeView view, FileManager fileManager) {
        super(repository, view, fileManager);
        this.view = view;
    }

    @Override
    protected boolean handleCommand(String choice) {
        if ("8".equals(choice)) {
            chooseLanguage();
            return true;
        }
        return super.handleCommand(choice);
    }

    private void chooseLanguage() {
        Locale selected = view.chooseLanguage(Messages.SUPPORTED_LOCALES);
        if (selected == null) {
            LOGGER.warning("Некоректний вибір мови");
            return;
        }
        view.setLocale(selected);
        view.displayLanguageChanged();
    }
}
