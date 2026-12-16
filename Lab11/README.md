# Лабораторна робота № 11

**Тема:** "Databases" <br>
**Мета роботи:** практично дослідити можливості використання реляційних баз даних, роботу з драйверами JDBC, створення та обробку запитів.

## Розділи

- [Постановка задачі](#постановка-задачі)
- [Модель бази даних](#модель-бази-даних)
- [Архітектура та реалізація](#архітектура-та-реалізація)
- [Результати виконання та тестування](#результати-виконання-та-тестування)

## Постановка задачі

<img width="600" height=auto alt="database_uml" src="https://github.com/user-attachments/assets/f91dea9d-b9cf-40a9-b9ae-b8da06a9824f" />

1. Створити та наповнити тестовими даними реляційну БД за моделлю (рис. вище).
2. Реалізувати консольний додаток на Java (JDBC), який виконує такі операції:
   - отримання списку всіх співробітників та всіх завдань;
   - отримання співробітників конкретного відділу;
   - додавання нового завдання для співробітника;
   - отримання списку завдань конкретного співробітника;
   - видалення співробітника.
3. Винести налаштування підключення до БД у файл властивостей та описати створення з'єднання в окремому класі.

## Модель бази даних

Для роботи використано сервер **MySQL 8.0.46** та інструмент адміністрування **MySQL Workbench**. 
База даних `company_db` (кодування `utf8mb4`) створюється та наповнюється скриптом
`sql/company_db.sql`.

| Таблиця | Поле | Тип | Обмеження |
|---|---|---|---|
| `departments` (Відділи) | `department_id` (Номер відділу) | `INT` | PK |
| | `name` (Назва) | `CHAR(30)` | NOT NULL |
| | `phone` (Телефон) | `CHAR(15)` | NULL (необ.) |
| `employees` (Співробітники) | `employee_id` (Номер співробітника) | `INT` | PK, AUTO_INCREMENT |
| | `last_name` (Прізвище) | `VARCHAR(20)` | NOT NULL |
| | `first_name` (Ім'я) | `VARCHAR(10)` | NOT NULL |
| | `position` (Посада) | `VARCHAR(20)` | NULL (необ.) |
| | `department_id` (Номер відділу) | `INT` | FK -> `departments` |
| `tasks` (Завдання) | `task_id` (Номер завдання) | `INT` | PK, AUTO_INCREMENT |
| | `description` (Опис завдання) | `VARCHAR(50)` | NOT NULL |
| | `employee_id` (Номер співробітника) | `INT` | FK -> `employees` |

* **Зв'язки:** `departments_employees_fk` (один відділ - багато співробітників) та `employees_tasks_fk` (один співробітник - багато завдань). Обидва зовнішні ключі мають `ON DELETE RESTRICT`, тому видалити відділ зі співробітниками або співробітника із завданнями напряму неможливо.
* **Тестові дані:** 4 відділи (один без телефону), 9 співробітників (один без посади) та 11 завдань.

**Фрагмент скрипту створення таблиць (company_db.sql):**

```sql
CREATE TABLE employees (
    employee_id   INT         NOT NULL AUTO_INCREMENT,
    last_name     VARCHAR(20) NOT NULL,
    first_name    VARCHAR(10) NOT NULL,
    position      VARCHAR(20) NULL,
    department_id INT         NOT NULL,
    CONSTRAINT employees_pk PRIMARY KEY (employee_id),
    CONSTRAINT departments_employees_fk FOREIGN KEY (department_id)
        REFERENCES departments (department_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE = InnoDB;
```

<hr>

MySQL Workbench після виконання скрипту:

<img width="890" height=auto alt="script_completion" src="https://github.com/user-attachments/assets/8aa87c36-2cc2-4d6c-ada0-177e3c8a9b14" />

<hr>

Початкові таблиці:

<img width="500" height=auto alt="initial_employee_table" src="https://github.com/user-attachments/assets/cdf55a87-7320-439d-abfa-36eaf75cebf5" />

<img width="500" height=auto alt="initial_task_table" src="https://github.com/user-attachments/assets/3e559e6b-241d-4ad3-960d-d1ab394d630e" />

<img width="500" height=auto alt="initial_dep_table" src="https://github.com/user-attachments/assets/5cabfb85-8456-4778-a6d2-29e7c689a174" />

## Архітектура та реалізація

* **Драйвер:** до `pom.xml` модуля додано залежність `com.mysql:mysql-connector-j:9.1.0`. Драйвер реєструється автоматично через механізм `ServiceLoader`, тому виклик `Class.forName(...)` не потрібен.
* **Файл властивостей (`src/main/resources/db.properties`):** містить параметри з'єднання `db.url`, `db.user`, `db.password`. Зміна сервера, бази даних або облікових даних не потребує зміни Java-коду.
* **`ConnectionFactory` (пакет `lab11.db`):** окремий тип для створення з'єднання. Метод `fromClasspath()` завантажує `db.properties` з classpath через `java.util.Properties` та перевіряє наявність обов'язкових параметрів, а метод `getConnection()` створює з'єднання через `DriverManager`.
* **Модель (пакет `lab11.model`):** записи (`record`) Employee та Task, які разом з основними полями містять назву відділу та ім'я співробітника, отримані через `JOIN`.
* **`CompanyDao` (пакет `lab11.dao`):** виконує всі запити до бази даних. Параметри передаються лише через `PreparedStatement`, що захищає від SQL-ін'єкцій. Ресурси JDBC (Connection, PreparedStatement, ResultSet) закриваються автоматично за допомогою `try-with-resources`.
* **Додавання завдання:** використовується `Statement.RETURN_GENERATED_KEYS`, що дозволяє отримати номер нового завдання, згенерований базою даних.
* **Видалення співробітника:** через обмеження зовнішнього ключа спочатку видаляються завдання співробітника, а потім сам співробітник. Обидві операції виконуються в одній транзакції (`setAutoCommit(false)`, `commit()`, `rollback()`), тому у разі помилки або відсутності співробітника база даних залишається без змін.
* **`CompanyApp`:** перевіряє з'єднання при запуску (виводить назву та версію СУБД через `DatabaseMetaData`), надає консольне меню для виконання запитів, перевіряє введені дані (ціле число, існування співробітника, довжина опису до 50 символів) та виводить результати у вигляді таблиць.

**Ключові фрагменти реалізації (ConnectionFactory.java, CompanyDao.java):**

```java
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
```

```java
public int deleteEmployee(int employeeId) throws SQLException {
    try (Connection con = connectionFactory.getConnection()) {
        con.setAutoCommit(false);
        try (PreparedStatement delTasks = con.prepareStatement(
                     "DELETE FROM tasks WHERE employee_id = ?");
             PreparedStatement delEmployee = con.prepareStatement(
                     "DELETE FROM employees WHERE employee_id = ?")) {
            delTasks.setInt(1, employeeId);
            int tasksDeleted = delTasks.executeUpdate();

            delEmployee.setInt(1, employeeId);
            if (delEmployee.executeUpdate() == 0) {
                con.rollback();
                return -1;
            }
            con.commit();
            return tasksDeleted;
        } catch (SQLException e) {
            con.rollback();
            throw e;
        }
    }
}
```

## Результати виконання та тестування

Під час запуску програма встановлює з'єднання та виводить інформацію про СУБД. Отримання списку всіх співробітників (команда `1`) на рисунку нижче. У співробітника без посади замість `NULL` виводиться «-».

<img width="800" height=auto alt="app_init_command_1" src="https://github.com/user-attachments/assets/a5b7796a-29aa-4d3a-9321-28facf8a849d" />

Отримання списку всіх завдань (команда `2`):

<img width="550" height=auto alt="command_2" src="https://github.com/user-attachments/assets/9087dd2f-e822-411e-a527-41c710e95559" />

Отримання списку співробітників зазначеного відділу (команда `3`, відділ `1`) та завдань зазначеного співробітника (команда `5`, співробітник `1`):

<img width="500" height=auto alt="command_3_1" src="https://github.com/user-attachments/assets/4e6a6dab-8aee-4c0e-9b70-2ed941405d87" />

<img width="500" height=auto alt="command_5_1" src="https://github.com/user-attachments/assets/8b8c7a61-e943-44d4-8ee7-97884113126c" />

Додавання завдання для співробітника (команда `4`, співробітник `3`) та перевірка його появи у списку завдань (команда `5`, співробітник `3`):

<img width="500" height=auto alt="command_4_3_5_3" src="https://github.com/user-attachments/assets/8b797803-81c1-48c0-8998-6429362105d5" />

Оновлення таблиці завдань (MySQL Workbench):

<img width="550" height=auto alt="new_task_table_12" src="https://github.com/user-attachments/assets/981ccd58-82a9-4c8d-b246-39aa84e5e060" />

Видалення співробітника (команда `6`, співробітник `2`) разом з його завданнями та перевірка списків співробітників і завдань після видалення:

<img width="500" height=auto alt="command_6_2_1" src="https://github.com/user-attachments/assets/de6163cc-f4f7-4a3a-8373-4dadcb93af68" />

<img width="650" height=auto alt="command2_minus_employee2" src="https://github.com/user-attachments/assets/6e64b32f-378e-4385-a377-761e907802ca" />

Зміни, внесені програмою, підтверджено запитами `SELECT` у MySQL Workbench:

<img width="650" height=auto alt="select_employees_result" src="https://github.com/user-attachments/assets/6c4f7373-ad37-4025-aead-ad6c77776335" />

<img width="650" height=auto alt="select_tasks_result" src="https://github.com/user-attachments/assets/44d8bcae-80e4-417e-8a88-97620dae5792" />

Також перевірено обробку некоректних даних: неіснуючий відділ (порожній список), неіснуючий співробітник для команд 4, 5, 6 (повідомлення «Співробітника №11 не існує.»), нечислове введення, порожній опис завдання та опис довший за 50 символів, невідома команда. <br>

<img width="500" height=auto alt="command_3_6" src="https://github.com/user-attachments/assets/9ff37d9b-2f61-41fb-b992-6420a0fb3a0a" />

<img width="350" height=auto alt="command_3_invalid" src="https://github.com/user-attachments/assets/289fd37d-932a-429c-824a-50d2f781e17b" />

<hr>

<img width="300" height=auto alt="command_4_11_invalid" src="https://github.com/user-attachments/assets/d899a66f-e49f-48ab-ab11-7e8ef6f1c7a9" />

<img width="300" height=auto alt="command_5_11_invalid" src="https://github.com/user-attachments/assets/4ed33fb5-096e-4845-93a3-bb15e179d461" />

<img width="300" height=auto alt="command_6_11_invalid" src="https://github.com/user-attachments/assets/5df04463-e716-425c-83c2-7a5ca761b90c" />

<hr>

<img width=auto height="290" alt="command_4_1_invalid" src="https://github.com/user-attachments/assets/284b5270-6b0f-48ea-8485-ace856133e9a" />

<img width=auto height="290" alt="command_4_1_long_invalid" src="https://github.com/user-attachments/assets/b14e5092-7397-4120-8b48-f1bf4827899f" />

<hr>

<img width="350" height=auto alt="unknown_command_7" src="https://github.com/user-attachments/assets/19e3fb26-f88c-4337-88e7-3e84e602286e" />

<hr>

У разі введення неправильного пароля в `db.properties` програма повідомляє про помилку з'єднання (`Access denied`) та завершує роботу.

<img width="890" height=auto alt="incorrect_password_exit" src="https://github.com/user-attachments/assets/b822d3df-f635-4db4-a942-b8687e2f8d7e" />

## Висновки

В ході лабораторної роботи було створено реляційну базу даних `company_db` 
у СУБД MySQL за допомогою MySQL Workbench, яка складається з трьох пов'язаних таблиць 
(відділи, співробітники, завдання) з первинними та зовнішніми ключами, та наповнено
її тестовими даними. <br> 
Розроблено консольний додаток, який працює з базою даних через JDBC-драйвер MySQL 
Connector/J. Параметри з'єднання винесено у файл властивостей, 
а створення з'єднання описано окремим типом `ConnectionFactory`, 
що відокремлює конфігурацію від коду програми. <br>
Усі запити виконуються через `PreparedStatement` з автоматичним закриттям ресурсів, ключ нового запису отримується через `RETURN_GENERATED_KEYS`, а видалення співробітника разом з його завданнями виконується в межах однієї транзакції, що забезпечує цілісність даних при обмеженнях зовнішніх ключів.
