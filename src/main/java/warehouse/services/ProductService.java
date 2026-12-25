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
            throw new IllegalArgumentException("Product must not be null");
        }
        if (product.getSupplier() == null || product.getSupplier().getId() <= 0) {
            throw new IllegalArgumentException("Supplier must not be null");
        }

        int supplierId = product.getSupplier().getId();
        Supplier supplier = supplierDAO.findSingleSupplier(supplierId);

        if (supplier == null) {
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

        return mapToResponse(savedProduct);
    }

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


    //Update Product Info
    public ProductResponse updateProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (product.getId() <= 0) {
            throw new IllegalArgumentException("Invalid product ID");
        }
        findProductEntity(product.getId());

        if (product.getSupplier() == null || product.getSupplier().getId() <= 0) {
            throw new IllegalArgumentException("Supplier must not be null");
        }
        Supplier supplier = supplierDAO.findSingleSupplier(product.getSupplier().getId());
        if (supplier == null) {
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

        return mapToResponse(updatedProduct);
    }

    @Transactional
    public void deleteProduct(int productId) {

        findProductEntity(productId);

        if (inventoryStockDAO.hasNonZeroStockForProduct(productId)) {
            throw new ProductDeletionConflictException(
                    "Cannot delete product. Stock must be zero across all warehouse locations."
            );
        }

        inventoryStockDAO.removeLocation(productId);

        boolean deleted = productDAO.deleteProduct(productId);

        if (!deleted) {
            throw new IllegalStateException(
                    "Failed to delete product with ID: " + productId
            );
        }
    }




}