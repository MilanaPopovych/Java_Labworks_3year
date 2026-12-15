package lab11.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Створює з'єднання з базою даних, беручи параметри з файлу властивостей.
 * Очікувані ключі: db.url, db.user, db.password.
 */
public class ConnectionFactory {
    public static final String DEFAULT_PROPERTIES = "db.properties";

    private final String url;
    private final String user;
    private final String password;

    private ConnectionFactory(Properties props) {
        this.url = require(props, "db.url");
        this.user = require(props, "db.user");
        this.password = props.getProperty("db.password", "");
    }

    // Завантажує параметри з файлу db.properties у classpath
    public static ConnectionFactory fromClasspath() {
        return fromClasspath(DEFAULT_PROPERTIES);
    }

    public static ConnectionFactory fromClasspath(String resourceName) {
        InputStream in = ConnectionFactory.class.getClassLoader().getResourceAsStream(resourceName);
        if (in == null) {
            throw new IllegalStateException("Файл властивостей не знайдено у classpath: " + resourceName);
        }
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            Properties props = new Properties();
            props.load(reader);
            return new ConnectionFactory(props);
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося прочитати " + resourceName, e);
        }
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String getUrl() {
        return url;
    }

    private static String require(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("У файлі властивостей відсутній параметр " + key);
        }
        return value.trim();
    }
}
