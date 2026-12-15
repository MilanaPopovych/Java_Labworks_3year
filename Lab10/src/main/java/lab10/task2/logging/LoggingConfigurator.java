package lab10.task2.logging;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

// логування: реєстратор FINE, консоль WARNING, файл FINE
public final class LoggingConfigurator {

    public static final String ROOT_LOGGER_NAME = "lab10";
    public static final Path DEFAULT_LOG_FILE = Path.of("logs", "lab10-shapes.log");
    public static final Level DEFAULT_LOGGER_LEVEL = Level.FINE;
    public static final Level DEFAULT_CONSOLE_LEVEL = Level.WARNING;
    public static final Level DEFAULT_FILE_LEVEL = Level.FINE;

    /* сильне посилання:
    JUL тримає реєстратори через слабкі посилання, і налаштування могли б загубитись. */
    private static Logger configuredLogger;

    private LoggingConfigurator() {
    }

    public static Logger configureDefault() throws IOException {
        return configure(DEFAULT_LOG_FILE, DEFAULT_LOGGER_LEVEL, DEFAULT_CONSOLE_LEVEL, DEFAULT_FILE_LEVEL);
    }

    public static synchronized Logger configure(Path logFile, Level loggerLevel,
                                                Level consoleLevel, Level fileLevel) throws IOException {
        Path parent = logFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Logger logger = Logger.getLogger(ROOT_LOGGER_NAME);
        reset(logger);
        logger.setLevel(loggerLevel);
        logger.setUseParentHandlers(false); // не дублювати повідомлення через обробник кореневого реєстратора

        Formatter formatter = new LineFormatter();

        ConsoleHandler console = new ConsoleHandler(); // пише в System.err
        console.setLevel(consoleLevel);
        console.setFormatter(formatter);
        logger.addHandler(console);

        FileHandler file = new FileHandler(logFile.toString(), true); // true — дописувати у файл
        file.setEncoding(StandardCharsets.UTF_8.name());
        file.setLevel(fileLevel);
        file.setFormatter(formatter);
        logger.addHandler(file);

        configuredLogger = logger;
        logger.config(() -> String.format("Логування налаштовано: реєстратор=%s, консоль=%s, файл=%s (%s)",
                loggerLevel, consoleLevel, fileLevel, logFile.toAbsolutePath()));
        return logger;
    }

    // метод звільнення лог-файлу
    public static synchronized void shutdown() {
        if (configuredLogger != null) {
            reset(configuredLogger);
            configuredLogger = null;
        }
    }

    // метод розсилки повідомлень кожного рівня, щоб показати фільтрацію
    public static void demonstrateLevels(Logger logger) {
        logger.finest("FINEST: деталізація найнижчого рівня (відкидається реєстратором)");
        logger.finer("FINER: детальне трасування (відкидається реєстратором)");
        logger.fine("FINE: налагоджувальне повідомлення (лише у файл)");
        logger.config("CONFIG: повідомлення про конфігурацію (лише у файл)");
        logger.info("INFO: інформаційне повідомлення (лише у файл)");
        logger.warning("WARNING: попередження (у файл і в консоль)");
        logger.severe("SEVERE: помилка (у файл і в консоль)");
    }

    private static void reset(Logger logger) {
        for (Handler handler : logger.getHandlers()) {
            logger.removeHandler(handler);
            handler.close();
        }
    }

    /* Формат рядка: 2026-12-09 10:15:30.123
    [INFO] lab10.task2.file.FileManager - повідомлення */
    static final class LineFormatter extends Formatter {
        private static final DateTimeFormatter TIME =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

        @Override
        public String format(LogRecord record) {
            StringBuilder sb = new StringBuilder()
                    .append(TIME.format(Instant.ofEpochMilli(record.getMillis())))
                    .append(" [").append(record.getLevel().getName()).append("] ")
                    .append(record.getLoggerName()).append(" - ")
                    .append(formatMessage(record))
                    .append(System.lineSeparator());
            if (record.getThrown() != null) {
                StringWriter sw = new StringWriter();
                record.getThrown().printStackTrace(new PrintWriter(sw));
                sb.append(sw);
            }
            return sb.toString();
        }
    }
}
