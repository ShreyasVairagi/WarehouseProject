package warehouse.services;

import org.springframework.stereotype.Service;
import warehouse.dao.InventoryStockDAO;
import warehouse.dao.ProductDAO;
import warehouse.dao.SupplierDAO;
import warehouse.dto.ProductResponse;
import warehouse.exceptions.ProductDeletionConflictException;
import warehouse.exceptions.ProductNotFoundException;
import warehouse.exceptions.SupplierNotFoundException;
import warehouse.model.Product;
import warehouse.model.Supplier;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {

    private final ProductDAO productDAO;
    private final SupplierDAO supplierDAO;
    private final InventoryStockDAO inventoryStockDAO;

    public ProductService(ProductDAO productDAO, SupplierDAO supplierDAO, InventoryStockDAO inventoryStockDAO) {
        this.productDAO = productDAO;
        this.supplierDAO = supplierDAO;
        this.inventoryStockDAO = inventoryStockDAO;
    }

    private static final Logger log =
            LoggerFactory.getLogger(ProductService.class);

    private ProductResponse mapToResponse(Product product) {
        Supplier supplier = product.getSupplier();
        Integer supplierId = (supplier != null) ? supplier.getId() : null;
        String supplierName = (supplier != null) ? supplier.getName() : null;

        if (supplierId != null && (supplierName == null || supplierName.isBlank())) {
            Supplier loadedSupplier = supplierDAO.findSingleSupplier(supplierId);
            if (loadedSupplier != null) {
                supplier = loadedSupplier;
                supplierName = loadedSupplier.getName();
            }
        }

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getBuyPrice(),
                product.getSellPrice(),
                product.getMinimumStock(),
                supplierId,
                supplierName
        );
    }

    public List<ProductResponse> viewAllProducts() {
        List<Product> products = productDAO.viewAllProducts();
        List<ProductResponse> responses = new ArrayList<>();

        for (Product product : products) {
            responses.add(mapToResponse(product));
        }

        return responses;
    }

    public ProductResponse addProduct(Product product) {
        if (product == null) {
            log.warn("Attempted to create product with null payload");
            throw new IllegalArgumentException("Product must not be null");
        }
        if (product.getSupplier() == null || product.getSupplier().getId() <= 0) {
            log.warn("Attempted to create product '{}' with missing or invalid supplier", product.getName());
            throw new IllegalArgumentException("Supplier must not be null");
        }

        int supplierId = product.getSupplier().getId();
        Supplier supplier = supplierDAO.findSingleSupplier(supplierId);

        if (supplier == null) {
            log.warn("Supplier with ID {} not found while creating product '{}'", supplierId, product.getName());
            throw new SupplierNotFoundException("Supplier with ID " + supplierId + " not found.");
        }

        Product productObject = new Product(
                product.getName(),
                product.getDescription(),
                product.getBuyPrice(),
                product.getSellPrice(),
                product.getMinimumStock(),
                supplier
        );

        int returnedId = productDAO.addProduct(productObject);

        Product savedProduct = new Product(
                returnedId,
                productObject.getName(),
                productObject.getDescription(),
                productObject.getBuyPrice(),
                productObject.getSellPrice(),
                productObject.getMinimumStock(),
                supplier
        );

        log.info("Created product ID {} ('{}') with supplier ID {}",
                savedProduct.getId(), savedProduct.getName(), supplierId);
        return mapToResponse(savedProduct);
    }

    //Helper method
    private Product findProductEntity(int productId) {
        Product foundProduct = productDAO.findSingleProduct(productId);

        if (foundProduct == null) {
            throw new ProductNotFoundException(
                    "Error: Product with ID " + productId + " not found."
            );
        }

        return foundProduct;
    }

    public ProductResponse findProduct(int productId) {
        Product foundProduct = findProductEntity(productId);
        return mapToResponse(foundProduct);
    }


    // Update Product Info
    public ProductResponse updateProduct(Product product) {
        if (product == null) {
            log.warn("Attempted to update product with null payload");
            throw new IllegalArgumentException("Product must not be null");
        }
        if (product.getId() <= 0) {
            log.warn("Attempted to update product with invalid ID: {}", product.getId());
            throw new IllegalArgumentException("Invalid product ID");
        }
        Product existing = findProductEntity(product.getId());

        if (product.getSupplier() == null || product.getSupplier().getId() <= 0) {
            log.warn("Attempted to update product ID {} ('{}') with missing or invalid supplier",
                    product.getId(), product.getName());
            throw new IllegalArgumentException("Supplier must not be null");
        }
        Supplier supplier = supplierDAO.findSingleSupplier(product.getSupplier().getId());
        if (supplier == null) {
            log.warn("Supplier with ID {} not found while updating product ID {} ('{}')",
                    product.getSupplier().getId(), product.getId(), product.getName());
            throw new SupplierNotFoundException(
                    "Error: Supplier with ID " + product.getSupplier().getId() + " not found."
            );
        }

        Product productObject = new Product(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getBuyPrice(),
                product.getSellPrice(),
                product.getMinimumStock(),
                supplier
        );

        int returnedId = productDAO.updateProduct(productObject);

        Product updatedProduct = new Product(
                returnedId,
                productObject.getName(),
                productObject.getDescription(),
                productObject.getBuyPrice(),
                productObject.getSellPrice(),
                productObject.getMinimumStock(),
                supplier
        );

        log.info("Updated product ID {} ('{}') with supplier ID {}",
                updatedProduct.getId(), updatedProduct.getName(), supplier.getId());

        return mapToResponse(updatedProduct);
    }

    @Transactional
    public void deleteProduct(int productId) {

        Product existing = findProductEntity(productId);

        if (inventoryStockDAO.hasNonZeroStockForProduct(productId)) {
            log.warn("Cannot delete product ID {} ('{}'): non-zero stock exists",
                    productId, existing.getName());
            throw new ProductDeletionConflictException(
                    "Cannot delete product. Stock must be zero across all warehouse locations."
            );
        }

        inventoryStockDAO.removeLocation(productId);

        boolean deleted = productDAO.deleteProduct(productId);

        if (!deleted) {
            log.warn("Failed to delete product ID {} ('{}')", productId, existing.getName());
            throw new IllegalStateException(
                    "Failed to delete product with ID: " + productId
            );
        }

        log.info("Deleted product ID {} ('{}')", productId, existing.getName());
    }




}