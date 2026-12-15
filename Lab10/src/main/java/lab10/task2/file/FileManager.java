package lab10.task2.file;

import lab10.task2.model.Shape;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

// екземплярний клас, щоб контролер отримував його ззовні (і в тестах можна підмінити)
public class FileManager {
    private static final Logger LOGGER = Logger.getLogger(FileManager.class.getName());

    // return true, якщо збереження пройшло успішно
    public boolean saveShapesToFile(String filePath, Shape[] shapes) {
        LOGGER.fine(() -> "Початок збереження у файл: " + filePath);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filePath))) {
            oos.writeObject(shapes);
            LOGGER.info(() -> "Збережено " + shapes.length + " фігур у файл: " + filePath);
            return true;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Помилка при збереженні у файл: " + filePath, e);
            return false;
        }
    }

    // return масив фігур або null, якщо файл не вдалося прочитати
    public Shape[] loadShapesFromFile(String filePath) {
        LOGGER.fine(() -> "Початок зчитування з файлу: " + filePath);
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filePath))) {
            Object data = ois.readObject();
            if (!(data instanceof Shape[] shapes)) {
                LOGGER.warning(() -> "Файл " + filePath + " не містить масиву фігур: " + data.getClass().getName());
                return null;
            }
            LOGGER.info(() -> "Завантажено " + shapes.length + " фігур з файлу: " + filePath);
            return shapes;
        } catch (IOException | ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "Помилка при зчитуванні з файлу: " + filePath, e);
            return null;
        }
    }
}
