package lab11;

import lab11.dao.CompanyDao;
import lab11.db.ConnectionFactory;
import lab11.model.Employee;
import lab11.model.Task;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

// Консольна програма для роботи з базою даних company_db
public class CompanyApp {
    private static final int MAX_DESCRIPTION = 50;

    private final CompanyDao dao;
    private final Scanner in;

    public CompanyApp(CompanyDao dao, Scanner in) {
        this.dao = dao;
        this.in = in;
    }

    public static void main(String[] args) {
        ConnectionFactory factory = ConnectionFactory.fromClasspath();
        // встановлення з'єднання з базою даних
        try (Connection con = factory.getConnection()) {
            DatabaseMetaData meta = con.getMetaData();
            System.out.println("З'єднання встановлено: " + meta.getDatabaseProductName()
                    + " " + meta.getDatabaseProductVersion() + " (" + factory.getUrl() + ")");
        } catch (SQLException e) {
            System.err.println("Не вдалося під'єднатися до БД: " + e.getMessage());
            System.err.println("Перевірте, що MySQL запущено, скрипт sql/company_db.sql виконано, "
                    + "а параметри у db.properties правильні.");
            return;
        }
        // виконання запитів за вибором користувача
        new CompanyApp(new CompanyDao(factory), new Scanner(System.in)).run();
    }

    public void run() {
        while (true) {
            printMenu();
            if (!in.hasNextLine()) {
                return;
            }
            String choice = in.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> printEmployees("Усі співробітники", dao.findAllEmployees());
                    case "2" -> printTasks("Усі завдання", dao.findAllTasks());
                    case "3" -> showEmployeesOfDepartment();
                    case "4" -> addTask();
                    case "5" -> showTasksOfEmployee();
                    case "6" -> deleteEmployee();
                    case "0" -> {
                        System.out.println("До побачення!");
                        return;
                    }
                    default -> System.out.println("Невідома команда: " + choice);
                }
            } catch (SQLException e) {
                System.err.println("Помилка БД: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("""

                Меню:
                1. Список усіх співробітників
                2. Список усіх завдань
                3. Співробітники зазначеного відділу
                4. Додати завдання співробітнику
                5. Завдання зазначеного співробітника
                6. Видалити співробітника
                0. Вихід""");
        System.out.print("Ваш вибір: ");
    }

    private void showEmployeesOfDepartment() throws SQLException {
        Integer deptId = readInt("Номер відділу: ");
        if (deptId == null) return;
        printEmployees("Співробітники відділу №" + deptId, dao.findEmployeesByDepartment(deptId));
    }

    private void addTask() throws SQLException {
        Integer empId = readInt("Номер співробітника: ");
        if (empId == null) return;
        if (!dao.employeeExists(empId)) {
            System.out.println("Співробітника №" + empId + " не існує.");
            return;
        }
        System.out.print("Опис завдання (до " + MAX_DESCRIPTION + " символів): ");
        String description = in.hasNextLine() ? in.nextLine().trim() : "";
        if (description.isEmpty() || description.length() > MAX_DESCRIPTION) {
            System.out.println("Опис має містити від 1 до " + MAX_DESCRIPTION + " символів.");
            return;
        }
        int taskId = dao.addTask(empId, description);
        System.out.println("Додано завдання №" + taskId + " для співробітника №" + empId + ".");
    }

    private void showTasksOfEmployee() throws SQLException {
        Integer empId = readInt("Номер співробітника: ");
        if (empId == null) return;
        if (!dao.employeeExists(empId)) {
            System.out.println("Співробітника №" + empId + " не існує.");
            return;
        }
        printTasks("Завдання співробітника №" + empId, dao.findTasksByEmployee(empId));
    }

    private void deleteEmployee() throws SQLException {
        Integer empId = readInt("Номер співробітника для видалення: ");
        if (empId == null) return;
        int tasksDeleted = dao.deleteEmployee(empId);
        if (tasksDeleted < 0) {
            System.out.println("Співробітника №" + empId + " не існує.");
        } else {
            System.out.println("Співробітника №" + empId + " видалено (разом із завданнями: "
                    + tasksDeleted + ").");
        }
    }

    private Integer readInt(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return null;
        String line = in.nextLine().trim();
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            System.out.println("Потрібно ввести ціле число.");
            return null;
        }
    }

    private static void printEmployees(String title, List<Employee> employees) {
        System.out.println("\n**** " + title + " (" + employees.size() + ") ****");
        System.out.printf("%3s | %-12s | %-8s | %-20s | %s%n", "№", "Прізвище", "Ім'я", "Посада", "Відділ");
        employees.forEach(System.out::println);
    }

    private static void printTasks(String title, List<Task> tasks) {
        System.out.println("\n**** " + title + " (" + tasks.size() + ") ****");
        System.out.printf("%3s | %-45s | %s%n", "№", "Опис", "Співробітник");
        if (tasks.isEmpty()) {
            System.out.println("(немає завдань)");
        }
        tasks.forEach(System.out::println);
    }
}
