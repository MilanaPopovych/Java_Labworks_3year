# Лабораторна робота № 10

**Тема:** Рефлексія, логування, інтернаціоналізація.  
**Мета роботи:** набуття практичних навичок у використанні механізму рефлексії для доступу до закритих полів класів, організації системи логування з різними рівнями та способами виведення повідомлень, створення інтернаціонального інтерфейсу користувача за допомогою `ResourceBundle`.

## Розділи

- [Task 1. Робота з рефлексією](#task-1-робота-з-рефлексією)
- [Task 2. Робота з системою логування](#task-2-робота-з-системою-логування)
- [Task 3. Робота з інтернаціоналізацією](#task-3-робота-з-інтернаціоналізацією)

## Task 1. Робота з рефлексією

### Постановка задачі

Розробити консольний додаток, який створює змінну типу `String` двома способами (як строковий літерал та введений з клавіатури), змінює її значення через рефлексію (доступ до закритого поля `value`) на програмно задане або введене значення та виводить рядок до і після зміни.

### Архітектура та реалізація

* **`StringModifier`:** отримує поле `value` через `getDeclaredField("value")` та відкриває доступ методом `setAccessible(true)`. Вміст масиву `value` копіюється з рядка-замінника в цільовий рядок без зміни посилання на об'єкт.
* **Сумісність версій Java:** підтримується як `char[]` (до Java 8), так і `byte[]` з полем `coder` (з Java 9). Після зміни скидаються поля `hash` та `hashIsZero` для коректного перерахунку `hashCode()`.
* **Доступ до `java.base`:** з Java 16 для рефлексії над `java.lang` потрібна опція JVM `--add-opens java.base/java.lang=ALL-UNNAMED`, про що програма повідомляє при перехопленні `InaccessibleObjectException`.
* **`StringReflectionApp`:** демонструє зміну інтернованого літерала `"Hello, Java!"` (зміна відображається в усіх посиланнях з String pool) та рядка, введеного з клавіатури.

**Ключовий фрагмент реалізації (`StringModifier.java`):**

```java
public static void modify(String target, String replacement) {
    Objects.requireNonNull(target, "target");
    Objects.requireNonNull(replacement, "replacement");
    if (target == replacement) {
        return;
    }
    try {
        Field valueField = accessibleField("value");
        valueField.set(target, copyArray(valueField.get(replacement)));

        Field coderField = accessibleFieldOrNull("coder");
        if (coderField != null) {
            coderField.setByte(target, coderField.getByte(replacement));
        }
        Field hashField = accessibleFieldOrNull("hash");
        if (hashField != null) {
            hashField.setInt(target, 0);
        }
        Field hashIsZeroField = accessibleFieldOrNull("hashIsZero");
        if (hashIsZeroField != null) {
            hashIsZeroField.setBoolean(target, false);
        }
    } catch (InaccessibleObjectException e) {
        throw new IllegalStateException(
                "Немає доступу до полів String. Запустіть JVM з опцією: " + REQUIRED_JVM_OPTION, e);
    } catch (ReflectiveOperationException e) {
        throw new IllegalStateException("Не вдалося змінити рядок через рефлексію", e);
    }
}
```

### Результати виконання та тестування

```text
Поле, що зберігає вміст рядка: private final byte[] value

1. Рядок-літерал, заміна задана програмно
До зміни: Hello, Java!
Після зміни: Bye, Java!
Інший літерал "Hello, Java!" тепер містить: Bye, Java! (той самий об'єкт: true)

2. Рядок, введений з клавіатури
Введіть рядок: Привіт, світ!
Введіть значення для заміни (Enter - значення за замовчуванням): Java Reflection
До зміни: Привіт, світ!
Після зміни: Java Reflection
Через інше посилання на той самий об'єкт: Java Reflection
```

Модульні тести (`StringModifierTest.java`, 9 тестів) підтверджують коректну зміну літералів і динамічних рядків, вплив на String pool, зміну кодування (`coder`), перерахунок `hashCode()` та обробку винятків.

## Task 2. Робота з системою логування

### Постановка задачі

Додати до програми керування фігурами (завдання 5.2) систему логування для фіксації ходу виконання, виведення помилок у консоль і запису повідомлень у текстовий файл. Продемонструвати фільтрацію повідомлень залежно від рівня реєстратора та обробника.

### Архітектура та реалізація

* **Архітектура MVC:** модель (`Shape`, `Rectangle`, `Triangle`, `Circle`, `ShapeColor`, `ShapeRepository`), представлення (`ShapeView`, `ConsoleShapeView`), контролер (`ShapeController`) та окремий менеджер файлів (`FileManager`).
* **`LoggingConfigurator`:** налаштовує `java.util.logging` для кореневого реєстратора пакету `lab10` (рівень `FINE`). Дочірні реєстратори класів успадковують ці налаштування.
* **Дворівнева фільтрація:**

| Рівень | Реєстратор `lab10` (FINE) | `ConsoleHandler` (WARNING) | `FileHandler` (FINE) |
|---|---|---|---|
| FINEST, FINER | відкидаються | - | - |
| FINE, CONFIG, INFO | пропускаються | ігноруються | записуються у файл |
| WARNING, SEVERE | пропускаються | виводяться в консоль | записуються у файл |

* **Логування подій:** генерація кожної фігури логується на рівні `FINER` (відкидається реєстратором), дії користувача і файлові операції - на рівнях `FINE`/`INFO` (лише у файл `logs/lab10-shapes.log` у UTF-8), помилки введення та винятки - на рівнях `WARNING`/`SEVERE` (у консоль і файл). При старті метод `demonstrateLevels()` надсилає тестові повідомлення всіх рівнів.

**Ключовий фрагмент (`LoggingConfigurator.java`):**

```java
Logger logger = Logger.getLogger(ROOT_LOGGER_NAME);
reset(logger);
logger.setLevel(loggerLevel);
logger.setUseParentHandlers(false);

Formatter formatter = new LineFormatter();

ConsoleHandler console = new ConsoleHandler();
console.setLevel(consoleLevel);
console.setFormatter(formatter);
logger.addHandler(console);

FileHandler file = new FileHandler(logFile.toString(), true);
file.setEncoding(StandardCharsets.UTF_8.name());
file.setLevel(fileLevel);
file.setFormatter(formatter);
logger.addHandler(file);
```

### Результати виконання та тестування

Вивід у консоль (команди `9`, `5 shapes.dat`, `6 nope.dat`, `0`):

```text
Рівні логування: реєстратор = FINE, консоль = WARNING, файл = FINE
Журнал: ...\logs\lab10-shapes.log
Демонстрація фільтрації (у консоль потраплять лише WARNING і SEVERE):
2026-12-15 05:14:43.295 [WARNING] lab10 - WARNING: попередження (у файл і в консоль)
2026-12-15 05:14:43.295 [SEVERE] lab10 - SEVERE: помилка (у файл і в консоль)

Оберіть команду: 2026-12-15 05:14:43.323 [WARNING] lab10.task2.controller.ShapeController - Некоректна команда меню: '9'
Некоректне введення, спробуйте ще раз.

Оберіть команду: Введіть шлях/ім'я файлу для збереження: Масив фігур збережено у файл: shapes.dat

Оберіть команду: Введіть шлях/ім'я файлу для зчитування: 2026-12-15 05:14:43.357 [SEVERE] lab10.task2.file.FileManager - Помилка при зчитуванні з файлу: nope.dat
java.io.FileNotFoundException: nope.dat (The system cannot find the file specified)
Не вдалося завантажити фігури з файлу: nope.dat

Оберіть команду: До побачення!
```

Вміст `logs/lab10-shapes.log` (фрагмент):

```text
2026-12-15 05:14:43.265 [CONFIG] lab10 - Логування налаштовано: реєстратор=FINE, консоль=WARNING, файл=FINE (...\logs\lab10-shapes.log)
2026-12-15 05:14:43.293 [FINE] lab10 - FINE: налагоджувальне повідомлення (лише у файл)
2026-12-15 05:14:43.293 [CONFIG] lab10 - CONFIG: повідомлення про конфігурацію (лише у файл)
2026-12-15 05:14:43.293 [INFO] lab10 - INFO: інформаційне повідомлення (лише у файл)
2026-12-15 05:14:43.295 [WARNING] lab10 - WARNING: попередження (у файл і в консоль)
2026-12-15 05:14:43.295 [SEVERE] lab10 - SEVERE: помилка (у файл і в консоль)
2026-12-15 05:14:43.322 [INFO] lab10.task2.controller.ShapeController - Програму керування фігурами запущено
2026-12-15 05:14:43.323 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 9
2026-12-15 05:14:43.323 [WARNING] lab10.task2.controller.ShapeController - Некоректна команда меню: '9'
2026-12-15 05:14:43.357 [INFO] lab10.task2.file.FileManager - Збережено 12 фігур у файл: shapes.dat
2026-12-15 05:14:43.357 [SEVERE] lab10.task2.file.FileManager - Помилка при зчитуванні з файлу: nope.dat
java.io.FileNotFoundException: nope.dat (The system cannot find the file specified)
2026-12-15 05:14:43.357 [INFO] lab10.task2.controller.ShapeController - Програму керування фігурами завершено
```

Тести `LoggingConfiguratorTest.java` (3 тести) та `ShapesTest.java` (9 тестів) перевіряють фільтрацію рівнів, успадкування конфігурації реєстраторів, запис стектрейсів та роботу MVC-компонентів.

## Task 3. Робота з інтернаціоналізацією

### Постановка задачі

Додати до програми із завдання 10.2 пункт меню "Вибір мови" для перемикання мови інтерфейсу за допомогою `ResourceBundle` та файлів ресурсів у папці `resources/location`.

### Архітектура та реалізація

* **Файли ресурсів (`src/main/resources/location`):** `messages.properties` (базовий, en), `messages_uk.properties`, `messages_en.properties`, `messages_de.properties` з єдиним набором ключів для меню, повідомлень, назв кольорів і шаблонів опису фігур.
* **`Messages`:** завантажує бандл через `ResourceBundle.getBundle("location.messages", locale, NO_FALLBACK)` (за відсутності мови використовується базовий файл замість локалі ОС) і форматує рядки через `MessageFormat`.
* **`LocalizedShapeView`:** реалізує `ShapeView`, отримує всі тексти з `Messages`, форматує числа відповідно до локалі та надає меню вибору мови.
* **`LocalizedShapeController`:** наслідує `ShapeController` і додає обробку пункту `8` ("Вибір мови") без дублювання бізнес-логіки.

**Ключовий фрагмент (`Messages.java`, `LocalizedShapeController.java`):**

```java
public static ResourceBundle loadBundle(Locale locale) {
    return ResourceBundle.getBundle(BUNDLE_BASE_NAME, locale, NO_FALLBACK);
}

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
```

```java
@Override
protected boolean handleCommand(String choice) {
    if ("8".equals(choice)) {
        chooseLanguage();
        return true;
    }
    return super.handleCommand(choice);
}
```

### Результати виконання та тестування

Приклад перемикання мов (8 -> 2 English, 4, 8 -> 3 Deutsch, 2, 0):

```text
--- Вибір мови ---
1. Українська (uk) *
2. English (en)
3. Deutsch (de)
Номер мови: Interface language: English

[****** MENU ******]
...
8. Choose language
0. Exit
Choose a command: 
Sorted by colour (Comparator):
 1. Triangle: colour [Red], area 4.00, base 4.00, height 2.00
...
Choose a command: 
--- Choose language ---
1. Українська (uk)
2. English (en) *
3. Deutsch (de)
Language number: Sprache der Oberfläche: Deutsch

[****** MENÜ ******]
...
8. Sprache wählen
0. Beenden
Befehl wählen: 
**** Ergebnisse der Flächenberechnung ****
Gesamtfläche der Rechtecke: 260,00
Gesamtfläche der Dreiecke: 93,00
Gesamtfläche der Kreise: 153,94
Gesamtfläche aller Formen: 506,94

Befehl wählen: 
Auf Wiedersehen!
```

Модульні тести (`InternationalizationTest.java`, 12 тестів) перевіряють наявність і повноту ключів у всіх `.properties` файлах, fallback-поведінку, локалізацію чисел і описів фігур, перемикання мов у меню та незалежність сортування від мови. Усі 33 тести проекту успішно пройдені.

## Висновки

В ході лабораторної роботи було розроблено три консольні додатки для роботи з рефлексією, логуванням та інтернаціоналізацією. За допомогою механізму рефлексії отримано доступ до закритого поля `value` класу `String` та змінено вміст незмінного рядка з урахуванням особливостей його внутрішнього подання (`byte[]` і `coder`) та обмежень модульної системи Java (`--add-opens`). Для програми керування фігурами налаштовано дворівневу систему логування `java.util.logging`, яка фільтрує повідомлення за рівнем реєстратора та спрямовує попередження і помилки в консоль, а детальний хід виконання - у текстовий файл. Використання `ResourceBundle` та файлів локалізації в папці `location` у поєднанні з архітектурою MVC дозволило реалізувати динамічне перемикання мови інтерфейсу (українська, англійська, німецька) без зміни бізнес-логіки програми.