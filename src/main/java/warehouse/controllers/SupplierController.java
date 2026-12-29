package warehouse.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.SupplierRequest;
import warehouse.dto.SupplierResponse;
import warehouse.services.SupplierService;
import warehouse.model.Supplier;

import java.net.URI;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/suppliers")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Suppliers", description = "Endpoints for managing warehouse suppliers")
public class SupplierController {
    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Operation(summary = "Get all suppliers", description = "Returns all warehouse suppliers")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Suppliers retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping
    public List<SupplierResponse> getAllSupplier(){
        return supplierService.viewAllSuppliers();
    }

    @Operation(summary = "Get supplier by ID", description = "Returns a single supplier by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier found"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    @GetMapping("/{id}")
    public SupplierResponse getSingleSupplier(@PathVariable int id){
        return supplierService.findSupplier(id);
    }

    @Operation(summary = "Create supplier", description = "Creates a new supplier and returns its Location header")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Supplier created"),
            @ApiResponse(responseCode = "400", description = "Invalid supplier request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "409", description = "Supplier already exists")
    })
    @PostMapping
    public ResponseEntity<SupplierResponse> addSupplier(
            @Valid @RequestBody SupplierRequest supplierRequest
    ){
        Supplier supplier = new Supplier(
                supplierRequest.getName(),
                supplierRequest.getPhone(),
                supplierRequest.getEmail(),
                supplierRequest.getAddress()
        );

        SupplierResponse created = supplierService.addSupplier(supplier);
        URI location = URI.create("/api/supplier/" + created.getId());

        return ResponseEntity
                .created(location)
                .body(created);
    }

    @Operation(summary = "Update supplier", description = "Updates an existing supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier updated"),
            @ApiResponse(responseCode = "400", description = "Invalid supplier request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    @PutMapping("/{id}")
    public ResponseEntity<SupplierResponse> updateSupplier(
            @PathVariable int id,
            @Valid @RequestBody SupplierRequest supplierRequest
    ){
        Supplier supplier = new Supplier(
                id,
                supplierRequest.getName(),
                supplierRequest.getPhone(),
                supplierRequest.getEmail(),
                supplierRequest.getAddress()
        );

        SupplierResponse updated = supplierService.updateSupplier(supplier);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updated);
    }

    @Operation(summary = "Delete supplier", description = "Deletes a supplier by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Supplier deleted"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Supplier not found"),
            @ApiResponse(responseCode = "409", description = "Supplier cannot be deleted because products reference it")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSupplier(@PathVariable int id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.noContent().build();
    }
}
