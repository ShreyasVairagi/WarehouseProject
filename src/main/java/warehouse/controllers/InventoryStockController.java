package warehouse.controllers;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.InventoryStockRequest;
import warehouse.dto.InventoryTransferRequest;
import warehouse.services.InventoryStockService;
import warehouse.dto.InventoryStockResponse;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/")
public class InventoryStockController {
    private final InventoryStockService inventoryService;


    public InventoryStockController(InventoryStockService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryStockResponse> viewAllInventory(){
        return inventoryService.viewAllStock();
    }

    @GetMapping("/total-value")
    public Double calculateInventoryValue(){
        return inventoryService.calculateInventoryValue();
    }

    @GetMapping("/product/{id}")
    public List<InventoryStockResponse> filterInventoryItems(@PathVariable int id){
        return inventoryService.viewStockForProduct(id);
    }

    @GetMapping("/location/{id}")
    public InventoryStockResponse viewStockAtLocation(@PathVariable String id){
        return inventoryService.viewStockAtLocation(id);
    }

    @GetMapping("/low-stock")
    public List<InventoryStockResponse> stocksBelowMin() {
        return inventoryService.getLowStockResponses();
    }

    @PostMapping("/receive")
    public ResponseEntity<List<InventoryStockResponse>> receiveStock(
            @Valid @RequestBody InventoryStockRequest request) {

        List<InventoryStockResponse> updated = inventoryService.receiveStock(
                request.getProductId(),
                request.getQuantity(),
                request.getEmployeeId(),
                request.getLocationId()
        );

        return ResponseEntity.ok(updated);
    }

    @PostMapping("/dispatch")
    public ResponseEntity<List<InventoryStockResponse>> dispatchStock(
            @Valid @RequestBody InventoryStockRequest request) {

        List<InventoryStockResponse> updated = inventoryService.dispatchStock(
                request.getProductId(),
                request.getQuantity(),
                request.getEmployeeId(),
                request.getLocationId()
        );

        return ResponseEntity.ok(updated);
    }

    @PostMapping("/transfer")
    public ResponseEntity<List<InventoryStockResponse>> transferStock(
            @Valid @RequestBody InventoryTransferRequest request) {

        List<InventoryStockResponse> updated = inventoryService.moveProduct(
                request.getProductId(),
                request.getQuantity(),
                request.getEmployeeId(),
                request.getSourceLocationId(),
                request.getDestinationLocationId()
        );

        return ResponseEntity.ok(updated);
    }

}
