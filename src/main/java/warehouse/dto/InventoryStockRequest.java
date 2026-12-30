package warehouse.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class InventoryStockRequest {

    @NotNull
    @Positive
    private Integer productId;

    @NotNull
    @Positive
    private Integer quantity;

    @NotBlank
    private String locationId;

    public InventoryStockRequest() {
    }

    public InventoryStockRequest(
            int productId,
            int quantity,
            String locationId) {
        this.productId = productId;
        this.quantity = quantity;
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

    public String getLocationId() {
        return locationId;
    }

    public void setLocationId(String locationId) {
        this.locationId = locationId;
    }
}