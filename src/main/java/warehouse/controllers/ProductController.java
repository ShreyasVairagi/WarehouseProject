package warehouse.controllers;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.ProductRequest;
import warehouse.dto.ProductResponse;
import warehouse.services.ProductService;
import warehouse.model.Product;
import warehouse.model.Supplier;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }


    @GetMapping
    public List<ProductResponse> getAllProducts() {
        return productService.viewAllProducts();
    }

    @GetMapping("/{id}")
    public ProductResponse getSingleProduct(@PathVariable int id) {
        return productService.findProduct(id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> addProduct(
            @Valid @RequestBody ProductRequest request) {

        Supplier supplier = new Supplier(request.getSupplierId());

        Product product = new Product(
                request.getName(),
                request.getDescription(),
                request.getBuyPrice(),
                request.getSellPrice(),
                request.getMinimumStock(),
                supplier
        );

        ProductResponse created = productService.addProduct(product);
        URI location = URI.create("/api/products/" + created.getId());

        return ResponseEntity
                .created(location)
                .body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable int id,
            @Valid @RequestBody ProductRequest request) {

        Supplier supplier = new Supplier(request.getSupplierId());

        Product product = new Product(
                id,
                request.getName(),
                request.getDescription(),
                request.getBuyPrice(),
                request.getSellPrice(),
                request.getMinimumStock(),
                supplier
        );

        ProductResponse updated = productService.updateProduct(product);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable int id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }


}