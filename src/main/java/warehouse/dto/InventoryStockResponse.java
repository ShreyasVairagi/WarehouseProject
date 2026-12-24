package warehouse.dto;

public class InventoryStockResponse {
    private int productId;
    private String locationId;
    private int quantity;

    public InventoryStockResponse() {
    }

    public InventoryStockResponse(int productId, String locationId, int quantity) {
        this.productId = productId;
        this.locationId = locationId;
        this.quantity = quantity;
    }

    public int getProductId() {
        return productId;
    }

    public String getLocationId() {
        return locationId;
    }

    public int getQuantity() {
        return quantity;
    }
}