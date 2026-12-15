import lab10.task2.logging.LoggingConfigurator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LoggingConfiguratorTest {

    @TempDir
    Path tempDir;

    private PrintStream originalErr;
    private ByteArrayOutputStream console;

    @BeforeEach
    void captureConsole() {
        originalErr = System.err;
        console = new ByteArrayOutputStream();
        // ConsoleHandler запам'ятовує System.err у момент створення
        System.setErr(new PrintStream(console, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restore() {
        LoggingConfigurator.shutdown();
        System.setErr(originalErr);
    }

    @Test
    void messagesAreFilteredByLoggerAndHandlerLevels() throws Exception {
        Path logFile = tempDir.resolve("logs").resolve("test.log"); // каталог створюється автоматично
        Logger logger = LoggingConfigurator.configure(logFile, Level.FINE, Level.WARNING, Level.FINE);

        LoggingConfigurator.demonstrateLevels(logger);
        LoggingConfigurator.shutdown(); // скидає буфери і закриває файл

        String file = Files.readString(logFile, StandardCharsets.UTF_8);
        String consoleText = console.toString(StandardCharsets.UTF_8);

        // нижче рівня реєстратора — не потрапляють нікуди
        assertFalse(file.contains("FINEST:"));
        assertFalse(file.contains("FINER:"));
        assertFalse(consoleText.contains("FINER:"));

        // у файл потрапляє все від FINE
        assertTrue(file.contains("[FINE]"), file);
        assertTrue(file.contains("[CONFIG]"), file);
        assertTrue(file.contains("[INFO]"), file);
        assertTrue(file.contains("[WARNING]"), file);
        assertTrue(file.contains("[SEVERE]"), file);
        assertTrue(file.contains("налагоджувальне повідомлення"), "кирилиця записується в UTF-8");

        // у консоль — тільки WARNING і SEVERE
        assertFalse(consoleText.contains("[INFO]"), consoleText);
        assertFalse(consoleText.contains("[FINE]"), consoleText);
        assertTrue(consoleText.contains("[WARNING]"), consoleText);
        assertTrue(consoleText.contains("[SEVERE]"), consoleText);
    }

    @Test
    void childLoggersUseConfiguredHandlers() throws Exception {
        Path logFile = tempDir.resolve("child.log");
        LoggingConfigurator.configure(logFile, Level.INFO, Level.SEVERE, Level.ALL);

        Logger child = Logger.getLogger("lab10.task2.file.FileManager");
        child.fine("дочірній FINE");       // відкидається реєстратором (рівень INFO успадковано)
        child.info("дочірній INFO");       // лише файл
        child.severe("дочірній SEVERE");   // файл і консоль
        LoggingConfigurator.shutdown();

        String file = Files.readString(logFile, StandardCharsets.UTF_8);
        String consoleText = console.toString(StandardCharsets.UTF_8);
        assertFalse(file.contains("дочірній FINE"));
        assertTrue(file.contains("lab10.task2.file.FileManager - дочірній INFO"));
        assertTrue(file.contains("дочірній SEVERE"));
        assertFalse(consoleText.contains("дочірній INFO"));
        assertTrue(consoleText.contains("дочірній SEVERE"));
    }

    @Test
    void errorsAreLoggedWithStackTrace() throws Exception {
        Path logFile = tempDir.resolve("errors.log");
        Logger logger = LoggingConfigurator.configure(logFile, Level.FINE, Level.WARNING, Level.FINE);
        logger.log(Level.SEVERE, "Помилка читання", new java.io.IOException("файл не знайдено"));
        LoggingConfigurator.shutdown();

        String file = Files.readString(logFile, StandardCharsets.UTF_8);
        assertTrue(file.contains("Помилка читання"));
        assertTrue(file.contains("java.io.IOException: файл не знайдено"));
        assertTrue(console.toString(StandardCharsets.UTF_8).contains("java.io.IOException"));
    }
}
