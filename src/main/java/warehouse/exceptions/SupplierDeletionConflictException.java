package warehouse.exceptions;

public class SupplierDeletionConflictException extends RuntimeException {
    public SupplierDeletionConflictException(String message) {
        super(message);
    }
}