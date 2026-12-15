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

**Ключовий фрагмент реалізації (StringModifier.java):**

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

<img width="700" height=auto alt="Знімок екрана 2026-12-15 030700" src="https://github.com/user-attachments/assets/3f48deaa-d9cc-4417-b6ee-5118d6bd3086" />

<img width="700" height=auto alt="Знімок екрана 2026-12-15 030631" src="https://github.com/user-attachments/assets/5e46ba9d-02eb-4477-bb34-503ebf0217c4" />

Модульні тести (`StringModifierTest.java`, 9 тестів) підтверджують коректну зміну літералів і динамічних рядків, вплив на String pool, зміну кодування (`coder`), перерахунок `hashCode()` та обробку винятків.

<img width="700" height=auto alt="Знімок екрана 2026-12-15 051048" src="https://github.com/user-attachments/assets/d0ab75d4-da86-4ddd-b477-40ad1ec0c1db" />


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

**Ключовий фрагмент реалізації (LoggingConfigurator.java):**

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

<img width="700" height=auto alt="task1_test_command_9" src="https://github.com/user-attachments/assets/f2dccd50-15a1-43fa-8185-296d8b767b65" />

<img width="700" height=auto alt="task1_test_command_5_valid" src="https://github.com/user-attachments/assets/00b84fe0-0ecd-4f80-9e53-be78254afd6a" />

<img width="700" height=auto alt="task1_test_command_6_invalid" src="https://github.com/user-attachments/assets/f4b583d8-ba0b-4fc6-8345-52dce62f26b6" />

<img width="350" height=auto alt="task1_command_0_exit" src="https://github.com/user-attachments/assets/90598e14-3aee-464d-b18a-dc2a930db351" />

Вміст `logs/lab10-shapes.log` (фрагмент):

<img width="700" height=auto alt="lab10_task1_log_snippet" src="https://github.com/user-attachments/assets/6df50f64-1c89-46d2-bb6a-8503f5e47e57" />

Порівняння виводу показує, що не всі повідомлення доходять до пункту призначення. Метод `demonstrateLevels()` надіслав 7 повідомлень, по одному на кожен рівень. До консолі дійшли лише 2 (WARNING і SEVERE), бо `ConsoleHandler` пропускає рівні від WARNING. У файл потрапили 5 (від FINE до SEVERE). FINEST і FINER не дійшли нікуди: їх відкинув сам реєстратор lab10 з рівнем FINE ще до передачі обробникам. З тієї ж причини ніде немає повідомлень про генерацію фігур рівня FINER, а дії користувача рівнів FINE та INFO є лише у файлі. <br>

Тести `LoggingConfiguratorTest.java` (3 тести) та ShapesTest.java (9 тестів) перевіряють фільтрацію рівнів, успадкування конфігурації реєстраторів, запис стектрейсів та роботу MVC-компонентів.

<img width="700" height=auto alt="image" src="https://github.com/user-attachments/assets/dc2b88fe-0ef4-495b-b3e6-37dd6cd411f0" />

<img width="880" height=auto alt="shapes_test_result" src="https://github.com/user-attachments/assets/1eb5319b-9667-44b7-929d-25ece9b3a4ff" />

## Task 3. Робота з інтернаціоналізацією

### Постановка задачі

Додати до програми із завдання 10.2 пункт меню "Вибір мови" для перемикання мови інтерфейсу за допомогою `ResourceBundle` та файлів ресурсів у папці `resources/location`.

### Архітектура та реалізація

* **Файли ресурсів (`src/main/resources/location`):** `messages.properties` (базовий, en), `messages_uk.properties`, `messages_en.properties`, `messages_de.properties` з єдиним набором ключів для меню, повідомлень, назв кольорів і шаблонів опису фігур.
* **`Messages`:** завантажує бандл через `ResourceBundle.getBundle("location.messages", locale, NO_FALLBACK)` (за відсутності мови використовується базовий файл замість локалі ОС) і форматує рядки через `MessageFormat`.
* **`LocalizedShapeView`:** реалізує `ShapeView`, отримує всі тексти з `Messages`, форматує числа відповідно до локалі та надає меню вибору мови.
* **`LocalizedShapeController`:** наслідує `ShapeController` і додає обробку пункту `8` ("Вибір мови") без дублювання бізнес-логіки.

**Ключові фрагменти реалізації (Messages.java, LocalizedShapeController.java):**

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

<img width="350" height=auto alt="lab10_task3_test_command_eng" src="https://github.com/user-attachments/assets/c48dd44a-e172-44f6-a5bd-c834a41de614" />

<img width="480" height=auto alt="Знімок екрана 2026-12-15 061441" src="https://github.com/user-attachments/assets/51a54165-55c6-471e-895c-e389d64dff5c" />

<img width="350" height=auto alt="Знімок екрана 2026-12-15 061528" src="https://github.com/user-attachments/assets/c252f493-fa6d-417a-8e06-3f55c36fc181" />

<img width="350" height=auto alt="image" src="https://github.com/user-attachments/assets/9b120f5a-eec7-4272-9729-877bac3fb0fe" />

Вміст `logs/lab10-shapes.log` (фрагмент):

<img width="780" height=auto alt="image" src="https://github.com/user-attachments/assets/d8e9bee0-64b3-48c5-8e8f-c0ddbca9f2f0" />

```text
2026-12-15 06:13:36.165 [CONFIG] lab10 - Логування налаштовано: реєстратор=FINE, консоль=WARNING, файл=FINE (C:\Users\polia\IdeaProjects\java_labs_26-27\logs\lab10-shapes.log)
2026-12-15 06:13:36.177 [INFO] lab10.task3.i18n.Messages - Мову інтерфейсу встановлено: uk (файл ресурсів для: 'uk')
2026-12-15 06:13:36.207 [FINE] lab10.task2.model.ShapeRepository - Згенеровано випадкових фігур: 12
2026-12-15 06:13:36.207 [FINE] lab10.task2.model.ShapeRepository - Сховище створено, кількість фігур: 12
2026-12-15 06:13:36.207 [INFO] lab10.task2.controller.ShapeController - Програму керування фігурами запущено
2026-12-15 06:13:41.760 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 8
2026-12-15 06:13:43.443 [INFO] lab10.task3.i18n.Messages - Мову інтерфейсу встановлено: en (файл ресурсів для: 'en')
2026-12-15 06:14:08.014 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 4
2026-12-15 06:14:08.014 [FINE] lab10.task2.model.ShapeRepository - Сортування за кольором
2026-12-15 06:14:48.418 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 8
2026-12-15 06:14:51.195 [INFO] lab10.task3.i18n.Messages - Мову інтерфейсу встановлено: de (файл ресурсів для: 'de')
2026-12-15 06:15:18.600 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 2
2026-12-15 06:15:18.606 [FINE] lab10.task2.model.ShapeRepository - Сумарні площі за типами: {class lab10.task2.model.Rectangle=469.0, class lab10.task2.model.Triangle=120.5, class lab10.task2.model.Circle=219.9114857512855}
2026-12-15 06:15:32.906 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 0
2026-12-15 06:15:32.906 [INFO] lab10.task2.controller.ShapeController - Програму керування фігурами завершено
```

Модульні тести (InternationalizationTest.java, 12 тестів) перевіряють наявність і повноту ключів у всіх `.properties` файлах, fallback-поведінку, локалізацію чисел і описів фігур, перемикання мов у меню та незалежність сортування від мови. Усі 33 тести проекту успішно пройдені.

<img width="600" height=auto alt="internationalization_unit_test_result" src="https://github.com/user-attachments/assets/4debdf51-0d3c-4e1b-9763-7f26124f434e" />

## Висновки

В ході лабораторної роботи було розроблено три консольні додатки для роботи з рефлексією, логуванням та інтернаціоналізацією. За допомогою механізму рефлексії отримано доступ до закритого поля `value` класу `String` та змінено вміст незмінного рядка з урахуванням особливостей його внутрішнього подання (`byte[]` і `coder`) та обмежень модульної системи Java (`--add-opens`). Для програми керування фігурами налаштовано дворівневу систему логування `java.util.logging`, яка фільтрує повідомлення за рівнем реєстратора та спрямовує попередження і помилки в консоль, а детальний хід виконання - у текстовий файл. Використання `ResourceBundle` та файлів локалізації в папці `location` у поєднанні з архітектурою MVC дозволило реалізувати динамічне перемикання мови інтерфейсу (українська, англійська, німецька) без зміни бізнес-логіки програми.
