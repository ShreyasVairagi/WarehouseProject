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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private static final Logger log =
            LoggerFactory.getLogger(InventoryStockService.class);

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
            log.warn("Invalid receive quantity {} for product ID {} at location '{}'", quantity, productId, locationId);
            throw new InvalidStockOperationException("Quantity must be greater than zero. Stock receipt cancelled.");
        }

        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            log.warn("Employee ID {} not found during stock receipt for product ID {}", employeeId, productId);
            throw new EmployeeNotFoundException("Employee not found! Stock receipt cancelled.");
        }

        Product existingProduct = productDAO.findSingleProduct(productId);
        if (existingProduct == null) {
            log.warn("Product ID {} not found during stock receipt by employee ID {}", productId, employeeId);
            throw new ProductNotFoundException("Error: Product with ID " + productId + " does not exist. Stock receipt cancelled.");
        }

        List<InventoryStock> existingQuantities = inventoryStockDAO.findStockForProduct(existingProduct);

        boolean hasLocationId = locationId != null && !locationId.trim().isEmpty();
        String normalizedLocationId = hasLocationId ? locationId.trim() : null;

        if (hasLocationId && !inventoryStockDAO.locationExists(normalizedLocationId)) {
            log.warn("Location '{}' does not exist during stock receipt for product ID {}", normalizedLocationId, productId);
            throw new InvalidStockOperationException("Error: Location ID '" + normalizedLocationId + "' does not exist. Stock receipt cancelled.");
        }
        if (existingQuantities.isEmpty() && !hasLocationId) {
            log.warn("Missing location ID for new stock receipt of product ID {}", productId);
            throw new InvalidStockOperationException("Error: Location ID is required for new stock. Stock receipt cancelled.");
        }

        int existingProductId = existingProduct.getId();

        Integer occupantId = hasLocationId ? inventoryStockDAO.findProductIdAtLocation(normalizedLocationId) : null;
        if (occupantId != null && occupantId != existingProductId) {
            throw new InvalidStockOperationException(
                    "Location " + normalizedLocationId + " is already assigned to another product."
            );
        }

        List<InventoryPlanner.StockAdjustmentAction> actions =
                InventoryPlanner.stockAddition(existingQuantities, quantity, normalizedLocationId);

        for (InventoryPlanner.StockAdjustmentAction action : actions) {
            String locId = action.getLocationId();
            int qtyChange = action.getQuantityChange();

            int currentBinTotal = inventoryStockDAO.getTotalStockAtLocation(locId);
            int maxCapacity = inventoryStockDAO.getLocationCapacity(locId);

            if ((currentBinTotal + qtyChange) > maxCapacity) {
                int availableSpace = maxCapacity - currentBinTotal;
                log.warn("Capacity exceeded for product ID {} at location '{}': requested {}, available {}",
                        existingProductId, locId, qtyChange, availableSpace);
                throw new StockCapacityException(
                        "Error: Location " + locId + " cannot fit " + qtyChange +
                                " items. Remaining capacity is only " + Math.max(0, availableSpace) +
                                ". Stock receipt cancelled."
                );
            }
        }

        for (InventoryPlanner.StockAdjustmentAction action : actions) {
            String locId = action.getLocationId();
            int qtyChange = action.getQuantityChange();

            if (action.addLocation()) {
                boolean success = inventoryStockDAO.addProductToLocation(existingProductId, locId, qtyChange);
                if (!success) {
                    log.warn("Failed to add product ID {} to location '{}' with quantity {}", existingProductId, locId, qtyChange);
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

        log.info("Received stock: product ID {}, location '{}', quantity {}", existingProductId, normalizedLocationId, quantity);
        return toStockResponses(inventoryStockDAO.findStockForProduct(existingProduct));
    }

    @Transactional
    public List<InventoryStockResponse> dispatchStock(int productId, int quantity, int employeeId, String locationId) {
        if (quantity < 1) {
            log.warn("Invalid dispatch quantity {} for product ID {} at location '{}'", quantity, productId, locationId);
            throw new InvalidStockOperationException("Quantity must be greater than zero. Stock dispatch cancelled.");
        }

        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            log.warn("Employee ID {} not found during stock dispatch for product ID {}", employeeId, productId);
            throw new EmployeeNotFoundException("Employee not found! Stock dispatch cancelled.");
        }

        Product existingProduct = productDAO.findSingleProduct(productId);
        if (existingProduct == null) {
            log.warn("Product ID {} not found during stock dispatch by employee ID {}", productId, employeeId);
            throw new ProductNotFoundException("Error: Product with ID " + productId + " does not exist. Stock dispatch cancelled.");
        }

        List<InventoryStock> existingQuantities = inventoryStockDAO.findStockForProduct(existingProduct);

        int totalAvailableStock = InventoryPlanner.calculateTotalStock(existingQuantities);
        if (totalAvailableStock < quantity) {
            log.warn("Insufficient stock for dispatch: product ID {}, location '{}', requested {}, available {}",
                    productId, locationId, quantity, totalAvailableStock);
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

        log.info("Dispatched stock: product ID {}, location '{}', quantity {}", existingProductId, locationId, quantity);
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
            log.warn("Invalid transfer quantity {} for product ID {} from '{}' to '{}'",
                    quantity, productId, sourceLocationId, destinationLocationId);
            throw new InvalidStockOperationException("Quantity must be greater than zero. Move cancelled.");
        }
        if (sourceLocationId == null || sourceLocationId.isBlank()
                || destinationLocationId == null || destinationLocationId.isBlank()) {
            log.warn("Missing source or destination location for transfer of product ID {}", productId);
            throw new InvalidStockOperationException("Source and destination location IDs are required. Move cancelled.");
        }
        if (sourceLocationId.equalsIgnoreCase(destinationLocationId)) {
            log.warn("Same source and destination location '{}' for transfer of product ID {}", sourceLocationId, productId);
            throw new InvalidStockOperationException("Source and destination locations must be different. Move cancelled.");
        }

        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            log.warn("Employee ID {} not found during transfer of product ID {}", employeeId, productId);
            throw new EmployeeNotFoundException("Employee not found! Move cancelled.");
        }

        Product existingProduct = productDAO.findSingleProduct(productId);
        if (existingProduct == null) {
            log.warn("Product ID {} not found during transfer by employee ID {}", productId, employeeId);
            throw new ProductNotFoundException("Error: Product with ID " + productId + " does not exist. Move cancelled.");
        }

        if (!inventoryStockDAO.locationExists(destinationLocationId)) {
            log.warn("Destination location '{}' does not exist for transfer of product ID {}", destinationLocationId, productId);
            throw new InvalidStockOperationException("Error: Destination location ID '" + destinationLocationId + "' does not exist.");
        }

        List<InventoryStock> stockList = inventoryStockDAO.findStockForProduct(existingProduct);
        InventoryStock sourceStock = InventoryPlanner.findAndValidateSourceStock(stockList, sourceLocationId, quantity);

        int currentDestBinTotal = inventoryStockDAO.getTotalStockAtLocation(destinationLocationId);
        int destCapacity = inventoryStockDAO.getLocationCapacity(destinationLocationId);
        if ((currentDestBinTotal + quantity) > destCapacity) {
            int availableSpace = Math.max(0, destCapacity - currentDestBinTotal);
            log.warn("Capacity exceeded for transfer of product ID {} to '{}': requested {}, available {}",
                    productId, destinationLocationId, quantity, availableSpace);
            throw new StockCapacityException("Error: Destination location " + destinationLocationId +
                    " cannot fit " + quantity + " items. Remaining space: " + availableSpace + ".");
        }

        boolean added = inventoryStockDAO.addProductToLocation(existingProduct.getId(), destinationLocationId, quantity);
        if (!added) {
            log.warn("Failed to add product ID {} to destination location '{}' during transfer", existingProduct.getId(), destinationLocationId);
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

        log.info("Transferred stock: product ID {}, source '{}', destination '{}', quantity {}",
                existingProduct.getId(), sourceLocationId, destinationLocationId, quantity);
        return toStockResponses(inventoryStockDAO.findStockForProduct(existingProduct));
    }

    public double calculateInventoryValue() {
        return inventoryStockDAO.getTotalInventoryValue();
    }

    public boolean locationExists(String locationId) {
        return inventoryStockDAO.locationExists(locationId);
    }


}
