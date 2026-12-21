package warehouse.controllers;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.ProductResponse;
import warehouse.dto.SupplierRequest;
import warehouse.dto.SupplierResponse;
import warehouse.managers.SupplierService;
import warehouse.model.Supplier;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {
    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    public List<SupplierResponse> getAllSupplier(){
        return supplierService.viewAllSuppliers();
    }

    @GetMapping("/{id}")
    public SupplierResponse getSingleSupplier(@PathVariable int id){
        return supplierService.findSupplier(id);
    }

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

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSupplier(@PathVariable int id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.noContent().build();
    }
}
