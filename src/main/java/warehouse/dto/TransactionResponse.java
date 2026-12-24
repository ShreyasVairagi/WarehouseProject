package warehouse.dto;

import warehouse.model.TransactionType;

import java.time.LocalDate;
import java.time.LocalTime;

public class TransactionResponse {

    private final int id;
    private final Integer productId;
    private final String productName;
    private final int employeeId;
    private final TransactionType type;
    private final int quantity;
    private final LocalDate date;
    private final LocalTime time;

    public TransactionResponse(
            int id,
            Integer productId,
            String productName,
            int employeeId,
            TransactionType type,
            int quantity,
            LocalDate date,
            LocalTime time
    ) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.employeeId = employeeId;
        this.type = type;
        this.quantity = quantity;
        this.date = date;
        this.time = time;
    }

    public int getId() {
        return id;
    }

    public Integer getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public TransactionType getType() {
        return type;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }
}