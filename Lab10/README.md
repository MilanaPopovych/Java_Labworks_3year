# Лабораторна робота № 10

**Тема:** Рефлексія, логування, інтернаціоналізація.  
**Мета роботи:** набуття практичних навичок у використанні механізму рефлексії для доступу до закритих полів класів, організації системи логування з різними рівнями та способами виведення повідомлень, створення інтернаціонального інтерфейсу користувача за допомогою `ResourceBundle`.

## Розділи

- [Task 1. Робота з рефлексією](#task-1-робота-з-рефлексією)
- [Task 2. Робота з системою логування](#task-2-робота-з-системою-логування)
- [Task 3. Робота з інтернаціоналізацією](#task-3-робота-з-інтернаціоналізацією)

## Task 1. Робота з рефлексією

### Постановка задачі

Написати консольний додаток, який створює змінну типу `String` і змінює її значення через рефлексію (доступ до закритого поля `value` класу `String`). Рядок створюється двома способами: як строковий літерал і як рядок, введений з клавіатури. Значення для заміни задається програмно або вводиться з клавіатури. Рядок виводиться до зміни і після.

### Архітектура та реалізація

* **`StringModifier`:** отримує поле `value` через `String.class.getDeclaredField("value")` і відкриває доступ до нього методом `setAccessible(true)`. Масив `value` копіюється з рядка-замінника в цільовий рядок, тому об'єкт лишається тим самим, а змінюється лише його вміст.

* **Тип поля `value`:** до Java 8 включно поле має тип `char[]`, а з Java 9 (Compact Strings) - `byte[]` разом із полем `coder` (кодування LATIN1 або UTF16). Клас працює з обома варіантами: копіює `value` і `coder`, а також скидає кешований хеш (`hash`, `hashIsZero`), щоб `hashCode()` після зміни повертав правильне значення.

* **Доступ до модуля `java.base`:** з Java 16 пакет `java.lang` закритий для глибокої рефлексії, тому програма запускається з опцією JVM `--add-opens java.base/java.lang=ALL-UNNAMED`. Без неї `setAccessible` кидає `InaccessibleObjectException`, і програма виводить підказку про потрібну опцію.

* **`StringReflectionApp`:**
  * Спосіб 1 - літерал `"Hello, Java!"` змінюється на програмно задане значення. Оскільки літерали інтерновані (String pool), інший такий самий літерал у програмі також отримує нове значення.
  * Спосіб 2 - рядок і значення для заміни вводяться з клавіатури (порожнє значення для заміни означає значення за замовчуванням). Зміна видна і через друге посилання на той самий об'єкт.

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
        Object replacementValue = valueField.get(replacement);
        valueField.set(target, copyArray(replacementValue));

        Field coderField = accessibleFieldOrNull("coder"); // з'явилось у Java 9
        if (coderField != null) {
            coderField.setByte(target, coderField.getByte(replacement));
        }
        Field hashField = accessibleFieldOrNull("hash");
        if (hashField != null) {
            hashField.setInt(target, 0); // хеш буде обчислено заново
        }
        Field hashIsZeroField = accessibleFieldOrNull("hashIsZero"); // з'явилось у Java 13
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

Запуск без опції `--add-opens`:

```text
До зміни: Hello, Java!
Помилка: Немає доступу до полів String. Запустіть JVM з опцією: --add-opens java.base/java.lang=ALL-UNNAMED
```

Модульні тести (`StringModifierTest.java`, 9 тестів) перевіряють зміну літерала і рядка, створеного під час виконання, вплив на String pool, заміну латиниці на кирилицю і навпаки (зміна `coder`), перерахунок `hashCode()`, незалежність масиву від рядка-замінника та обробку `null`-аргументів.

## Task 2. Робота з системою логування

### Постановка задачі

Додати до програми із завдання 5.2 (система керування фігурами зі збереженням у файл) систему логування для фіксації ходу виконання програми та виведення повідомлень про помилки в консоль, а також вивід повідомлень у текстовий файл. Продемонструвати, що з урахуванням рівня реєстратора і способу виведення не всі повідомлення доходять до місця призначення.

### Архітектура та реалізація

* **Структура MVC:** модель (`Shape`, `Rectangle`, `Triangle`, `Circle`, `ShapeColor`, `ShapeRepository`), представлення (інтерфейс `ShapeView` та реалізація `ConsoleShapeView`), контролер (`ShapeController`). Робота з файлами винесена в окремий клас `FileManager`, який передається в контролер через конструктор. Модель не містить тексту для користувача: опис фігур, назви кольорів і повідомлення формує представлення.

* **`LoggingConfigurator`:** налаштовує `java.util.logging` для реєстратора `lab10`. Усі класи програми використовують реєстратори з іменами своїх класів (`lab10.task2.file.FileManager` тощо), тому успадковують його рівень та обробники.

* **Два рівні фільтрації:**

| Рівень | Реєстратор `lab10` (FINE) | `ConsoleHandler` (WARNING) | `FileHandler` (FINE) |
|---|---|---|---|
| FINEST, FINER | відкидаються | - | - |
| FINE, CONFIG, INFO | пропускаються | не виводяться | записуються у файл |
| WARNING, SEVERE | пропускаються | виводяться в консоль | записуються у файл |

* **Що логується:** запуск і завершення програми, обрані команди меню (FINE), збереження і завантаження фігур (INFO), некоректне введення (WARNING), помилки роботи з файлами разом зі стеком виклику (SEVERE). Генерація кожної фігури логується на рівні FINER, тому ці повідомлення відкидаються реєстратором і не потрапляють нікуди.

* **Демонстрація:** при старті `LoggingConfigurator.demonstrateLevels()` надсилає по одному повідомленню кожного рівня - у консолі з'являються лише WARNING і SEVERE, у файлі - усе від FINE.

* Лог-файл `logs/lab10-shapes.log` записується в кодуванні UTF-8 у режимі дописування. Формат рядка задає власний `Formatter`: час, рівень, ім'я реєстратора, повідомлення.

**Ключовий фрагмент (`LoggingConfigurator.java`):**

```java
Logger logger = Logger.getLogger(ROOT_LOGGER_NAME);
reset(logger);
logger.setLevel(loggerLevel);
logger.setUseParentHandlers(false); // не дублювати повідомлення через обробник кореневого реєстратора

Formatter formatter = new LineFormatter();

ConsoleHandler console = new ConsoleHandler(); // пише в System.err
console.setLevel(consoleLevel);
console.setFormatter(formatter);
logger.addHandler(console);

FileHandler file = new FileHandler(logFile.toString(), true); // true - дописувати у файл
file.setEncoding(StandardCharsets.UTF_8.name());
file.setLevel(fileLevel);
file.setFormatter(formatter);
logger.addHandler(file);
```

### Результати виконання та тестування

Вивід у консоль (меню пропущено; введено команди `9`, `5 shapes.dat`, `6 nope.dat`, `0`):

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

Вміст файлу `logs/lab10-shapes.log` за той самий запуск (рядки стеку виклику пропущено):

```text
2026-12-15 05:14:43.265 [CONFIG] lab10 - Логування налаштовано: реєстратор=FINE, консоль=WARNING, файл=FINE (...\logs\lab10-shapes.log)
2026-12-15 05:14:43.293 [FINE] lab10 - FINE: налагоджувальне повідомлення (лише у файл)
2026-12-15 05:14:43.293 [CONFIG] lab10 - CONFIG: повідомлення про конфігурацію (лише у файл)
2026-12-15 05:14:43.293 [INFO] lab10 - INFO: інформаційне повідомлення (лише у файл)
2026-12-15 05:14:43.295 [WARNING] lab10 - WARNING: попередження (у файл і в консоль)
2026-12-15 05:14:43.295 [SEVERE] lab10 - SEVERE: помилка (у файл і в консоль)
2026-12-15 05:14:43.304 [FINE] lab10.task2.model.ShapeRepository - Згенеровано випадкових фігур: 12
2026-12-15 05:14:43.307 [FINE] lab10.task2.model.ShapeRepository - Сховище створено, кількість фігур: 12
2026-12-15 05:14:43.322 [INFO] lab10.task2.controller.ShapeController - Програму керування фігурами запущено
2026-12-15 05:14:43.323 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 9
2026-12-15 05:14:43.323 [WARNING] lab10.task2.controller.ShapeController - Некоректна команда меню: '9'
2026-12-15 05:14:43.323 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 5
2026-12-15 05:14:43.323 [FINE] lab10.task2.file.FileManager - Початок збереження у файл: shapes.dat
2026-12-15 05:14:43.357 [INFO] lab10.task2.file.FileManager - Збережено 12 фігур у файл: shapes.dat
2026-12-15 05:14:43.357 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 6
2026-12-15 05:14:43.357 [FINE] lab10.task2.file.FileManager - Початок зчитування з файлу: nope.dat
2026-12-15 05:14:43.357 [SEVERE] lab10.task2.file.FileManager - Помилка при зчитуванні з файлу: nope.dat
java.io.FileNotFoundException: nope.dat (The system cannot find the file specified)
2026-12-15 05:14:43.357 [FINE] lab10.task2.controller.ShapeController - Обрано команду: 0
2026-12-15 05:14:43.357 [INFO] lab10.task2.controller.ShapeController - Програму керування фігурами завершено
```

У файлі відсутні повідомлення FINEST і FINER (зокрема "Згенеровано фігуру #..."), а в консолі - повідомлення FINE, CONFIG та INFO.

Модульні тести `LoggingConfiguratorTest.java` (3 тести) перевіряють фільтрацію за рівнем реєстратора і обробників, успадкування налаштувань дочірніми реєстраторами та запис стеку виклику для помилок. `ShapesTest.java` (9 тестів) перевіряє обчислення площ, сортування (повертає копію і не змінює модель), пошук, збереження і зчитування файлу, обробку відсутнього або некоректного файлу, команди меню та роботу контролера з підміненим `FileManager`.

## Task 3. Робота з інтернаціоналізацією

### Постановка задачі

До програми із завдання 10.2 додати в меню пункт "Вибір мови" для відображення інтерфейсу іншими мовами. Використати клас `ResourceBundle`, а файли з даними для різних мов розмістити в папці `resources/location`.

### Архітектура та реалізація

* **Файли ресурсів (`src/main/resources/location`):** `messages.properties` (базовий, англійська), `messages_uk.properties`, `messages_en.properties`, `messages_de.properties`. У кожному файлі однаковий набір ключів: пункти меню, підказки, повідомлення про помилки, шаблони опису фігур (`shape.rectangle`, ...), назви кольорів (`color.RED`, ...), рядки статистики площ (`area.Rectangle`, ...).

* **`Messages`:** завантажує набір ресурсів через `ResourceBundle.getBundle("location.messages", locale, control)`. Використовується `Control.getNoFallbackControl`, щоб за відсутності файлу для мови підставлявся базовий `messages.properties`, а не мова операційної системи. Рядки з аргументами форматуються через `MessageFormat`.

* **`LocalizedShapeView`:** реалізує той самий інтерфейс `ShapeView`, що й `ConsoleShapeView`, але бере всі тексти з `Messages`. Числа форматуються відповідно до мови (`7,07` для uk/de, `7.07` для en). Метод `chooseLanguage()` показує список мов (назва мови її ж мовою, поточна позначена `*`).

* **`LocalizedShapeController`:** розширює `ShapeController` з 10.2 і додає лише команду `8` - "Вибір мови". Решта команд меню успадковується без змін.

* Сортування за кольором виконується в моделі за порядком `ShapeColor`, тому результат однаковий для будь-якої мови інтерфейсу.

**Ключовий фрагмент (Messages.java, LocalizedShapeController.java):**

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

Введено команди: 8 -> 2 (English), 4, 8 -> 3 (Deutsch), 2, 0 (повтори меню пропущено):

```text
[****** МЕНЮ ******]
1. Показати поточні фігури
2. Обчислити сумарні площі
3. Сортувати за площею
4. Сортувати за кольором
5. Зберегти фігури у файл
6. Завантажити фігури з файлу
7. Пошук фігур за мінімальною площею
8. Вибір мови
0. Вихід
Оберіть команду: 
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
 2. Triangle: colour [Red], area 17.50, base 7.00, height 5.00
 3. Triangle: colour [Blue], area 56.00, base 14.00, height 8.00
 4. Triangle: colour [Blue], area 4.00, base 8.00, height 1.00
 5. Rectangle: colour [Blue], area 6.00, width 3.00, height 2.00
 6. Triangle: colour [Green], area 7.00, base 7.00, height 2.00
 7. Triangle: colour [Green], area 1.50, base 1.00, height 3.00
 8. Rectangle: colour [Yellow], area 180.00, width 15.00, height 12.00
 9. Rectangle: colour [Yellow], area 60.00, width 5.00, height 12.00
10. Triangle: colour [White], area 3.00, base 3.00, height 2.00
11. Circle: colour [White], area 153.94, radius 7.00
12. Rectangle: colour [White], area 14.00, width 1.00, height 14.00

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

Модульні тести (InternationalizationTest.java, 12 тестів) перевіряють, що для кожної мови існує окремий файл у папці `location` з тим самим набором ключів, що й базовий, переклад пунктів меню, перехід до базового файлу для непідтримуваної мови незалежно від мови системи, локалізацію опису фігур і формату чисел, перемикання мови через пункт меню, збереження поточної мови при некоректному виборі, незалежність порядку сортування від мови та введення числа з комою. Усі 33 тести модуля проходять успішно.

## Висновки

В ході лабораторної роботи було розроблено три консольні програми. За допомогою рефлексії отримано доступ до закритого поля `value` класу `String` і змінено вміст "незмінного" рядка, причому з'ясовано, що з Java 9 поле має тип `byte[]`, а з Java 16 для такого доступу потрібно відкрити пакет `java.lang` опцією `--add-opens`. Для програми керування фігурами налаштовано систему логування `java.util.logging` з двома обробниками: фільтрація на рівні реєстратора та окремі рівні для консолі й файлу дозволили виводити в консоль лише попередження і помилки, а у файл - повний хід виконання програми. Використання `ResourceBundle` і файлів ресурсів у папці `location` дало змогу перемикати мову інтерфейсу під час роботи програми, а розділення програми за шаблоном MVC - додати локалізоване представлення і пункт "Вибір мови" без дублювання логіки контролера.
