package lab10.task3.i18n;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.logging.Logger;

// локалізовані рядки інтерфейсу з resources/location через ResourceBundle
public class Messages {
    private static final Logger LOGGER = Logger.getLogger(Messages.class.getName());

    public static final String BUNDLE_BASE_NAME = "location.messages";
    public static final Locale UKRAINIAN = Locale.of("uk");
    public static final List<Locale> SUPPORTED_LOCALES = List.of(UKRAINIAN, Locale.ENGLISH, Locale.GERMAN);

    // без переходу до мови ОС: якщо файлу немає, береться базовий messages.properties
    private static final ResourceBundle.Control NO_FALLBACK =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private Locale locale;
    private ResourceBundle bundle;

    public Messages(Locale locale) {
        setLocale(locale);
    }

    public static ResourceBundle loadBundle(Locale locale) {
        return ResourceBundle.getBundle(BUNDLE_BASE_NAME, locale, NO_FALLBACK);
    }

    public final void setLocale(Locale locale) {
        this.locale = Objects.requireNonNull(locale, "locale");
        this.bundle = loadBundle(locale);
        LOGGER.info(() -> "Мову інтерфейсу встановлено: " + locale.toLanguageTag()
                + " (файл ресурсів для: '" + bundle.getLocale() + "')");
    }

    public Locale getLocale() {
        return locale;
    }

    // рядок за ключем; з аргументами форматується через MessageFormat
    public String get(String key, Object... args) {
        String pattern;
        try {
            pattern = bundle.getString(key);
        } catch (MissingResourceException e) {
            LOGGER.warning(() -> "Відсутній ключ локалізації '" + key + "' для " + locale);
            return "!" + key + "!";
        }
        return args.length == 0 ? pattern : new MessageFormat(pattern, locale).format(args);
    }

    // назва мови її ж мовою з великої літери: "Українська", "English", "Deutsch"
    public static String languageName(Locale locale) {
        String name = locale.getDisplayLanguage(locale);
        return name.isEmpty() ? locale.toLanguageTag()
                : name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }
}
