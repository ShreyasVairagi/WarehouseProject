package warehouse.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import warehouse.dao.EmployeeDAO;
import warehouse.dao.InventoryStockDAO;
import warehouse.dao.ProductDAO;
import warehouse.dao.TransactionDAO;
import warehouse.dto.InventoryStockResponse;
import warehouse.exceptions.*;
import warehouse.model.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class InventoryStockService {

    private final InventoryStockDAO inventoryStockDAO;
    private final ProductDAO productDAO;
    private final EmployeeDAO employeeDAO;
    private final TransactionDAO transactionDAO;

    public InventoryStockService(InventoryStockDAO inventoryStockDAO, ProductDAO productDAO, EmployeeDAO employeeDAO, TransactionDAO transactionDAO) {
        this.inventoryStockDAO = inventoryStockDAO;
        this.productDAO = productDAO;
        this.employeeDAO = employeeDAO;
        this.transactionDAO = transactionDAO;
    }

    public List<InventoryStockResponse> viewAllStock() {
        List<InventoryStock> stockList = inventoryStockDAO.viewAllStock();
        List<InventoryStockResponse> responses = new ArrayList<>();

        for (InventoryStock stock : stockList) {
            responses.add(new InventoryStockResponse(
                    stock.getProduct().getId(),
                    stock.getLocation().getLocationID(),
                    stock.getQuantity()
            ));
        }

        return responses;
    }

    public List<InventoryStockResponse> viewStockForProduct(int productId) {
        List<InventoryStock> stockList = inventoryStockDAO.findStockForProduct(new Product(productId));

        List<InventoryStockResponse> responses = new ArrayList<>();

        for (InventoryStock stock : stockList) {
            responses.add(new InventoryStockResponse(
                    stock.getProduct().getId(),
                    stock.getLocation().getLocationID(),
                    stock.getQuantity()
            ));
        }

        return responses;
    }

    public InventoryStockResponse viewStockAtLocation(String locationId) {
        if (locationId == null || locationId.isBlank()) {
            throw new IllegalArgumentException("Location ID cannot be null or blank.");
        }

        StorageLocation location = new StorageLocation(locationId, 0, ' ', 0, 0);
        List<InventoryStock> stockList = inventoryStockDAO.stockAtLocation(location);

        if (stockList.isEmpty()) {
            throw new StockNotFoundException("No stock found at location: " + locationId);
        }

        InventoryStock stock = stockList.get(0);
        return new InventoryStockResponse(
                stock.getProduct().getId(),
                stock.getLocation().getLocationID(),
                stock.getQuantity()
        );
    }

    public List<InventoryStockResponse> getLowStockResponses() {
        List<Product> products = productDAO.viewAllProducts();
        if (products.isEmpty()) {
            return List.of();
        }

        Map<Integer, List<InventoryStock>> stockByProductId =
                inventoryStockDAO.findAllStockGroupedByProductId();

        List<InventoryStockResponse> responses = new ArrayList<>();
        for (Product product : products) {
            List<InventoryStock> stockList = stockByProductId.getOrDefault(
                    product.getId(),
                    Collections.emptyList()
            );

            int totalQuantity = InventoryPlanner.calculateTotalStock(stockList);
            if (totalQuantity <= product.getMinimumStock()) {
                if (stockList.isEmpty()) {
                    responses.add(new InventoryStockResponse(product.getId(), "NONE", 0));
                } else {
                    for (InventoryStock stock : stockList) {
                        responses.add(new InventoryStockResponse(
                                product.getId(),
                                stock.getLocation().getLocationID(),
                                stock.getQuantity()
                        ));
                    }
                }
            }
        }

        return responses;
    }

    //Mapper
    private List<InventoryStockResponse> toStockResponses(List<InventoryStock> stocks) {
        List<InventoryStockResponse> responses = new ArrayList<>(stocks.size());
        for (InventoryStock stock : stocks) {
            responses.add(new InventoryStockResponse(
                    stock.getProduct().getId(),
                    stock.getLocation().getLocationID(),
                    stock.getQuantity()
            ));
        }
        return responses;
    }

    @Transactional
    public List<InventoryStockResponse> receiveStock(int productId, int quantity, int employeeId, String locationId) {
        if (quantity < 1) {
            throw new InvalidStockOperationException("Quantity must be greater than zero. Stock receipt cancelled.");
        }

        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            throw new EmployeeNotFoundException("Employee not found! Stock receipt cancelled.");
        }

        Product existingProduct = productDAO.findSingleProduct(productId);
        if (existingProduct == null) {
            throw new ProductNotFoundException("Error: Product with ID " + productId + " does not exist. Stock receipt cancelled.");
        }

        List<InventoryStock> existingQuantities = inventoryStockDAO.findStockForProduct(existingProduct);

        boolean hasLocationId = locationId != null && !locationId.trim().isEmpty();
        if (hasLocationId && !inventoryStockDAO.locationExists(locationId)) {
            throw new InvalidStockOperationException("Error: Location ID '" + locationId + "' does not exist. Stock receipt cancelled.");
        }
        if (existingQuantities.isEmpty() && !hasLocationId) {
            throw new InvalidStockOperationException("Error: Location ID is required for new stock. Stock receipt cancelled.");
        }

        List<InventoryPlanner.StockAdjustmentAction> actions =
                InventoryPlanner.stockAddition(existingQuantities, quantity, locationId);

        int existingProductId = existingProduct.getId();
        for (InventoryPlanner.StockAdjustmentAction action : actions) {
            String locId = action.getLocationId();
            int qtyChange = action.getQuantityChange();

            int currentBinTotal = inventoryStockDAO.getTotalStockAtLocation(locId);
            int maxCapacity = inventoryStockDAO.getLocationCapacity(locId);

            if ((currentBinTotal + qtyChange) > maxCapacity) {
                int availableSpace = maxCapacity - currentBinTotal;
                throw new StockCapacityException("Error: Location " + locId + " cannot fit " + qtyChange +
                        " items. Total physical space remaining in this bin is only " + Math.max(0, availableSpace) +
                        " (shared with other products). Stock receipt cancelled.");
            }

            if (action.addLocation()) {
                boolean success = inventoryStockDAO.addProductToLocation(existingProductId, locId, qtyChange);
                if (!success) {
                    throw new InvalidStockOperationException("Stock receipt cancelled due to database error during stock addition.");
                }
            } else {
                inventoryStockDAO.updateQuantity(existingProductId, locId, qtyChange);
            }
        }

        Transaction transaction = new Transaction(
                existingProduct,
                existingProduct.getName(),
                employee,
                quantity,
                TransactionType.IN,
                LocalDate.now(),
                LocalTime.now()
        );
        transactionDAO.add(transaction);

        return toStockResponses(inventoryStockDAO.findStockForProduct(existingProduct));
    }

    @Transactional
    public List<InventoryStockResponse> dispatchStock(int productId, int quantity, int employeeId, String locationId) {
        if (quantity < 1) {
            throw new InvalidStockOperationException("Quantity must be greater than zero. Stock dispatch cancelled.");
        }

        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            throw new EmployeeNotFoundException("Employee not found! Stock dispatch cancelled.");
        }

        Product existingProduct = productDAO.findSingleProduct(productId);
        if (existingProduct == null) {
            throw new ProductNotFoundException("Error: Product with ID " + productId + " does not exist. Stock dispatch cancelled.");
        }

        List<InventoryStock> existingQuantities = inventoryStockDAO.findStockForProduct(existingProduct);

        int totalAvailableStock = InventoryPlanner.calculateTotalStock(existingQuantities);
        if (totalAvailableStock < quantity) {
            throw new InvalidStockOperationException("Error: Cannot remove " + quantity +
                    " items. Total available stock across all locations is only " + totalAvailableStock +
                    ". Stock dispatch cancelled.");
        }

        List<InventoryPlanner.StockAdjustmentAction> actions =
                InventoryPlanner.stockReduction(existingQuantities, quantity, locationId);

        int existingProductId = existingProduct.getId();
        for (InventoryPlanner.StockAdjustmentAction action : actions) {
            if (action.removeLocation()) {
                inventoryStockDAO.removeLocation(existingProductId, action.getLocationId());
            } else {
                inventoryStockDAO.updateQuantity(existingProductId, action.getLocationId(), action.getQuantityChange());
            }
        }

        Transaction transaction = new Transaction(
                existingProduct,
                existingProduct.getName(),
                employee,
                quantity,
                TransactionType.OUT,
                LocalDate.now(),
                LocalTime.now()
        );
        transactionDAO.add(transaction);

        return toStockResponses(inventoryStockDAO.findStockForProduct(existingProduct));
    }

    @Transactional
    public List<InventoryStockResponse> moveProduct(
            int productId,
            int quantity,
            int employeeId,
            String sourceLocationId,
            String destinationLocationId
    ) {
        if (quantity < 1) {
            throw new InvalidStockOperationException("Quantity must be greater than zero. Move cancelled.");
        }
        if (sourceLocationId == null || sourceLocationId.isBlank()
                || destinationLocationId == null || destinationLocationId.isBlank()) {
            throw new InvalidStockOperationException("Source and destination location IDs are required. Move cancelled.");
        }
        if (sourceLocationId.equalsIgnoreCase(destinationLocationId)) {
            throw new InvalidStockOperationException("Source and destination locations must be different. Move cancelled.");
        }

        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            throw new EmployeeNotFoundException("Employee not found! Move cancelled.");
        }

        Product existingProduct = productDAO.findSingleProduct(productId);
        if (existingProduct == null) {
            throw new ProductNotFoundException("Error: Product with ID " + productId + " does not exist. Move cancelled.");
        }

        if (!inventoryStockDAO.locationExists(destinationLocationId)) {
            throw new InvalidStockOperationException("Error: Destination location ID '" + destinationLocationId + "' does not exist.");
        }

        List<InventoryStock> stockList = inventoryStockDAO.findStockForProduct(existingProduct);
        InventoryStock sourceStock = InventoryPlanner.findAndValidateSourceStock(stockList, sourceLocationId, quantity);

        int currentDestBinTotal = inventoryStockDAO.getTotalStockAtLocation(destinationLocationId);
        int destCapacity = inventoryStockDAO.getLocationCapacity(destinationLocationId);
        if ((currentDestBinTotal + quantity) > destCapacity) {
            int availableSpace = Math.max(0, destCapacity - currentDestBinTotal);
            throw new StockCapacityException("Error: Destination location " + destinationLocationId +
                    " cannot fit " + quantity + " items. Remaining space: " + availableSpace + ".");
        }

        boolean added = inventoryStockDAO.addProductToLocation(existingProduct.getId(), destinationLocationId, quantity);
        if (!added) {
            throw new InvalidStockOperationException("Failed to add product to destination location. Move cancelled.");
        }

        inventoryStockDAO.updateQuantity(existingProduct.getId(), sourceLocationId, -quantity);

        if (sourceStock.getQuantity() - quantity == 0) {
            inventoryStockDAO.removeLocation(existingProduct.getId(), sourceLocationId);
        }

        Transaction transaction = new Transaction(
                existingProduct,
                existingProduct.getName(),
                employee,
                quantity,
                TransactionType.MOVE,
                LocalDate.now(),
                LocalTime.now()
        );
        transactionDAO.add(transaction);

        return toStockResponses(inventoryStockDAO.findStockForProduct(existingProduct));
    }

    public double calculateInventoryValue() {
        return inventoryStockDAO.getTotalInventoryValue();
    }

    public boolean locationExists(String locationId) {
        return inventoryStockDAO.locationExists(locationId);
    }


}
