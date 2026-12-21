package warehouse.dto;

public class ProductResponse {

    private final int id;
    private final String name;
    private final String description;
    private final double buyPrice;
    private final double sellPrice;
    private final int minimumStock;
    private final int supplierId;
    private final String supplierName;

    public ProductResponse(
            int id,
            String name,
            String description,
            double buyPrice,
            double sellPrice,
            int minimumStock,
            int supplierId,
            String supplierName
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.minimumStock = minimumStock;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getBuyPrice() {
        return buyPrice;
    }

    public double getSellPrice() {
        return sellPrice;
    }

    public int getMinimumStock() {
        return minimumStock;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }
}