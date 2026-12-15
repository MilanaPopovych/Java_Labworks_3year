-- Лабораторна робота 11
DROP DATABASE IF EXISTS company_db;
CREATE DATABASE company_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE company_db;

-- Відділи
CREATE TABLE departments (
    department_id INT         NOT NULL,
    name          CHAR(30)    NOT NULL,
    phone         CHAR(15)    NULL,          -- (O)
    CONSTRAINT departments_pk PRIMARY KEY (department_id)
) ENGINE = InnoDB;

-- Співробітники
CREATE TABLE employees (
    employee_id   INT         NOT NULL AUTO_INCREMENT,
    last_name     VARCHAR(20) NOT NULL,
    first_name    VARCHAR(10) NOT NULL,
    position      VARCHAR(20) NULL,          -- (O)
    department_id INT         NOT NULL,
    CONSTRAINT employees_pk PRIMARY KEY (employee_id),
    CONSTRAINT departments_employees_fk FOREIGN KEY (department_id)
        REFERENCES departments (department_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE = InnoDB;

-- Завдання
CREATE TABLE tasks (
    task_id       INT         NOT NULL AUTO_INCREMENT,
    description   VARCHAR(50) NOT NULL,
    employee_id   INT         NOT NULL,
    CONSTRAINT tasks_pk PRIMARY KEY (task_id),
    CONSTRAINT employees_tasks_fk FOREIGN KEY (employee_id)
        REFERENCES employees (employee_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE = InnoDB;

-- Наповнення даними

INSERT INTO departments (department_id, name, phone) VALUES
    (1, 'Розробка',            '+380441234501'),
    (2, 'Тестування',          '+380441234502'),
    (3, 'Бухгалтерія',         '+380441234503'),
    (4, 'Відділ кадрів',       NULL);

INSERT INTO employees (last_name, first_name, position, department_id) VALUES
    ('Шевченко',  'Олена',   'Team Lead',         1),
    ('Коваленко', 'Андрій',  'Java-розробник',    1),
    ('Бондаренко','Ірина',   'Java-розробник',    1),
    ('Мельник',   'Дмитро',  NULL,                1),
    ('Ткаченко',  'Марія',   'QA-інженер',        2),
    ('Кравчук',   'Олег',    'QA-інженер',        2),
    ('Олійник',   'Наталія', 'Головний бухгалтер',3),
    ('Лисенко',   'Сергій',  'Бухгалтер',         3),
    ('Руденко',   'Тетяна',  'HR-менеджер',       4);

INSERT INTO tasks (description, employee_id) VALUES
    ('Спланувати спринт',                         1),
    ('Провести code review',                      1),
    ('Реалізувати REST API для замовлень',        2),
    ('Виправити помилку авторизації',             2),
    ('Оптимізувати SQL-запити звітів',            3),
    ('Налаштувати CI/CD',                         4),
    ('Написати тест-кейси для модуля оплати',     5),
    ('Регресійне тестування релізу 2.1',          6),
    ('Підготувати квартальний звіт',              7),
    ('Нарахувати заробітну плату',                8),
    ('Провести співбесіди на посаду розробника',  9);

-- Перевірка
SELECT * FROM departments;
SELECT * FROM employees;
SELECT * FROM tasks;
