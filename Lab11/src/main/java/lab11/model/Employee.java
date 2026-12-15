package lab11.model;

/** Співробітник. position — необов'язкове поле (може бути null). */
public record Employee(int id, String lastName, String firstName, String position,
                       int departmentId, String departmentName) {

    @Override
    public String toString() {
        return String.format("%3d | %-12s | %-8s | %-20s | %d (%s)",
                id, lastName, firstName, position == null ? "—" : position,
                departmentId, departmentName);
    }
}
