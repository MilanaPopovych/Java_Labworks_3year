package lab11.dao;

import lab11.db.ConnectionFactory;
import lab11.model.Employee;
import lab11.model.Task;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// запити до бази даних company_db
public class CompanyDao {
    private static final String EMPLOYEE_SELECT = """
            SELECT e.employee_id, e.last_name, e.first_name, e.position,
                   e.department_id, d.name AS department_name
            FROM employees e
            JOIN departments d ON d.department_id = e.department_id
            """;

    private static final String TASK_SELECT = """
            SELECT t.task_id, t.description, t.employee_id,
                   CONCAT(e.last_name, ' ', e.first_name) AS employee_name
            FROM tasks t
            JOIN employees e ON e.employee_id = t.employee_id
            """;

    private final ConnectionFactory connectionFactory;

    public CompanyDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    // список усіх співробітників
    public List<Employee> findAllEmployees() throws SQLException {
        return queryEmployees(EMPLOYEE_SELECT + "ORDER BY e.employee_id");
    }

    // список співробітників зазначеного відділу
    public List<Employee> findEmployeesByDepartment(int departmentId) throws SQLException {
        return queryEmployees(EMPLOYEE_SELECT + "WHERE e.department_id = ? ORDER BY e.last_name",
                departmentId);
    }

    // список усіх завдань
    public List<Task> findAllTasks() throws SQLException {
        return queryTasks(TASK_SELECT + "ORDER BY t.task_id");
    }

    // список завдань зазначеного співробітника
    public List<Task> findTasksByEmployee(int employeeId) throws SQLException {
        return queryTasks(TASK_SELECT + "WHERE t.employee_id = ? ORDER BY t.task_id", employeeId);
    }

    public boolean employeeExists(int employeeId) throws SQLException {
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM employees WHERE employee_id = ?")) {
            ps.setInt(1, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /* Метод, що додає завдання для співробітника.
     Повертає номер створеного завдання (згенерований БД)
     */
    public int addTask(int employeeId, String description) throws SQLException {
        String sql = "INSERT INTO tasks (description, employee_id) VALUES (?, ?)";
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, description);
            ps.setInt(2, employeeId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("БД не повернула номер нового завдання");
            }
        }
    }

    /* Метод видалення співробітника разом з його завданнями в одній транзакції
     (зовнішній ключ tasks -> employees не дозволяє видалити співробітника із завданнями).
     Повертає кількість видалених завдань, або -1 якщо співробітника не знайдено
     */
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

    private List<Employee> queryEmployees(String sql, Object... params) throws SQLException {
        List<Employee> result = new ArrayList<>();
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = prepare(con, sql, params);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Employee(
                        rs.getInt("employee_id"),
                        rs.getString("last_name"),
                        rs.getString("first_name"),
                        rs.getString("position"),
                        rs.getInt("department_id"),
                        rs.getString("department_name").trim()));
            }
        }
        return result;
    }

    private List<Task> queryTasks(String sql, Object... params) throws SQLException {
        List<Task> result = new ArrayList<>();
        try (Connection con = connectionFactory.getConnection();
             PreparedStatement ps = prepare(con, sql, params);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Task(
                        rs.getInt("task_id"),
                        rs.getString("description"),
                        rs.getInt("employee_id"),
                        rs.getString("employee_name")));
            }
        }
        return result;
    }

    private static PreparedStatement prepare(Connection con, String sql, Object... params)
            throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
        return ps;
    }
}
