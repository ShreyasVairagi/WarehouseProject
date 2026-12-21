package warehouse.exceptions;

public class ProductDeletionConflictException extends RuntimeException {
    public ProductDeletionConflictException(String message) {
        super(message);
    }
}