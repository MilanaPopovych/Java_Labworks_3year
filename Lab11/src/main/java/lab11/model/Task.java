package lab11.model;

/** Завдання, закріплене за співробітником. */
public record Task(int id, String description, int employeeId, String employeeName) {

    @Override
    public String toString() {
        return String.format("%3d | %-45s | %d (%s)", id, description, employeeId, employeeName);
    }
}
