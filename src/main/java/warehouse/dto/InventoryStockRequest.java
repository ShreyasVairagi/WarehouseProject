package warehouse.dto;

import jakarta.validation.constraints.Min;

public class InventoryStockRequest {

    @Min(1)
    private int productId;

    @Min(1)
    private int quantity;

    @Min(1)
    private int employeeId;

    private String locationId;

    public InventoryStockRequest() {
    }

    public InventoryStockRequest(int productId, int quantity, int employeeId, String locationId) {
        this.productId = productId;
        this.quantity = quantity;
        this.employeeId = employeeId;
        this.locationId = locationId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(int employeeId) {
        this.employeeId = employeeId;
    }

    public String getLocationId() {
        return locationId;
    }

    public void setLocationId(String locationId) {
        this.locationId = locationId;
    }
}