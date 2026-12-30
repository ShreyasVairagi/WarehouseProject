package warehouse.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import warehouse.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException e) {
        ErrorResponse body = new ErrorResponse("Bad Request", e.getMessage(), 400);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalStateException(IllegalStateException e) {
        ErrorResponse body = new ErrorResponse("Internal Server Error", e.getMessage(), 500);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception e) {
        ErrorResponse body = new ErrorResponse("Internal Server Error", "An unexpected error occurred.", 500);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = (fieldError != null && fieldError.getDefaultMessage() != null)
                ? fieldError.getDefaultMessage()
                : "Validation failed";

        ErrorResponse body = new ErrorResponse("Bad Request", message, 400);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFoundException(ProductNotFoundException e) {
        ErrorResponse body = new ErrorResponse("Not Found", e.getMessage(), 404);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(ProductDeletionConflictException.class)
    public ResponseEntity<ErrorResponse> handleProductDeletionConflict(
            ProductDeletionConflictException e) {

        ErrorResponse body = new ErrorResponse(
                "Conflict",
                e.getMessage(),
                409
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(SupplierNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSupplierNotFoundException(SupplierNotFoundException e) {
        ErrorResponse body = new ErrorResponse("Not Found", e.getMessage(), 404);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(SupplierDeletionConflictException.class)
    public ResponseEntity<ErrorResponse> handleSupplierDeletionConflict(SupplierDeletionConflictException ex) {

        ErrorResponse body = new ErrorResponse(
                "Conflict",
                ex.getMessage(),
                409
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEmployeeNotFoundException(EmployeeNotFoundException e) {
        ErrorResponse body = new ErrorResponse("Not Found", e.getMessage(), 404);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(EmployeeDeletionConflictException.class)
    public ResponseEntity<ErrorResponse> handleEmployeeDeletionConflict(EmployeeDeletionConflictException ex) {
        ErrorResponse body = new ErrorResponse(
                "Conflict",
                ex.getMessage(),
                409
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(StockNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStockNotFoundException(StockNotFoundException e) {
        ErrorResponse body = new ErrorResponse("Not Found", e.getMessage(), 404);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(InvalidStockOperationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidStockOperationException(InvalidStockOperationException e) {
        ErrorResponse body = new ErrorResponse("Bad Request", e.getMessage(), 400);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTransactionNotFoundException(TransactionNotFoundException e) {
        ErrorResponse body = new ErrorResponse("Not Found", e.getMessage(), 404);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(StockCapacityException.class)
    public ResponseEntity<ErrorResponse> handleStockCapacityException(StockCapacityException e) {
        ErrorResponse body = new ErrorResponse("Conflict", e.getMessage(), 409);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }



}