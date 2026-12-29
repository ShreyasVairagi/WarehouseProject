package warehouse.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.ProductRequest;
import warehouse.dto.ProductResponse;
import warehouse.services.ProductService;
import warehouse.model.Product;
import warehouse.model.Supplier;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.net.URI;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/api/products")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Products", description = "Endpoints for managing warehouse products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "Get all products", description = "Returns all warehouse products")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Products retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping
    public List<ProductResponse> getAllProducts() {
        return productService.viewAllProducts();
    }

    @Operation(summary = "Get product by ID", description = "Returns a single warehouse product by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    @GetMapping("/{id}")
    public ProductResponse getSingleProduct(@PathVariable int id) {
        return productService.findProduct(id);
    }

    @Operation(
            summary = "Create product",
            description = "Creates a new warehouse product and returns its Location header"
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Product details to create",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(
                            name = "LaptopExample",
                            summary = "Sample business laptop payload",
                            value = """
                                {
                                  "name": "Laptop",
                                  "description": "Business laptop",
                                  "buyPrice": 450.00,
                                  "sellPrice": 600.00,
                                  "minimumStock": 10,
                                  "supplierId": 1
                                }
                                """
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Product created"),
            @ApiResponse(responseCode = "400", description = "Invalid product request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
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

    @Operation(summary = "Update product", description = "Updates an existing warehouse product")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product updated"),
            @ApiResponse(responseCode = "400", description = "Invalid product request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Product or supplier not found")
    })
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

    @Operation(summary = "Delete product", description = "Deletes a warehouse product by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product deleted"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product cannot be deleted because it has stock")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable int id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }


}