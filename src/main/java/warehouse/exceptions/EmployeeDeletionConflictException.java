package warehouse.exceptions;

public class EmployeeDeletionConflictException extends RuntimeException {
    public EmployeeDeletionConflictException(String message) {
        super(message);
    }
}