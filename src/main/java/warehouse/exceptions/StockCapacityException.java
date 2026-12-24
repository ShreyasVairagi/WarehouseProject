package warehouse.exceptions;

public class StockCapacityException extends RuntimeException {
    public StockCapacityException(String message) {
        super(message);
    }
}