package warehouse.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.InventoryStockRequest;
import warehouse.dto.InventoryTransferRequest;
import warehouse.exceptions.EmployeeNotFoundException;
import warehouse.services.InventoryStockService;
import warehouse.dto.InventoryStockResponse;

import warehouse.dao.EmployeeDAO;
import warehouse.model.Employee;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/inventory/")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Inventory", description = "Endpoints for viewing stock levels, valuation, and recording stock movements")
public class InventoryStockController {
    private final InventoryStockService inventoryService;
    private final EmployeeDAO employeeDAO;


    public InventoryStockController(InventoryStockService inventoryService, EmployeeDAO employeeDAO) {
        this.inventoryService = inventoryService;
        this.employeeDAO = employeeDAO;
    }

    @Operation(summary = "View all inventory", description = "Returns all inventory stock records")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Inventory retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping
    public List<InventoryStockResponse> viewAllInventory(){
        return inventoryService.viewAllStock();
    }

    @Operation(summary = "Calculate total inventory value", description = "Returns the total monetary value of current warehouse stock")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Inventory value calculated successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping("/total-value")
    public Double calculateInventoryValue(){
        return inventoryService.calculateInventoryValue();
    }

    @Operation(summary = "Get stock by product ID", description = "Returns inventory records for a specific product")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product inventory retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    @GetMapping("/product/{id}")
    public List<InventoryStockResponse> filterInventoryItems(@PathVariable int id){
        return inventoryService.viewStockForProduct(id);
    }

    @Operation(summary = "Get stock by location ID", description = "Returns the inventory record at a specific storage location")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Location inventory retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "404", description = "Location not found")
    })
    @GetMapping("/location/{id}")
    public InventoryStockResponse viewStockAtLocation(@PathVariable String id){
        return inventoryService.viewStockAtLocation(id);
    }

    @Operation(summary = "Get low-stock items", description = "Returns inventory records below their minimum stock threshold")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Low-stock items retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping("/low-stock")
    public List<InventoryStockResponse> stocksBelowMin() {
        return inventoryService.getLowStockResponses();
    }

    @Operation(summary = "Receive stock", description = "Records incoming stock for a product at a location and returns updated stock records")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock received successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid stock request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Product, employee, or location not found")
    })
    @PostMapping("/receive")
    public ResponseEntity<List<InventoryStockResponse>> receiveStock(
            @Valid @RequestBody InventoryStockRequest request, @AuthenticationPrincipal Jwt jwt) {

        Employee employee = employeeDAO.findByEmail(jwt.getSubject());
        if (employee == null){
            throw new EmployeeNotFoundException("Employee not found");
        }

        List<InventoryStockResponse> updated = inventoryService.receiveStock(
                request.getProductId(),
                request.getQuantity(),
                employee.getId(),
                request.getLocationId()
        );

        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Dispatch stock", description = "Deducts outgoing stock for a product at a location and returns updated stock records")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock dispatched successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid stock request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Product, employee, or location not found"),
            @ApiResponse(responseCode = "409", description = "Insufficient stock to complete dispatch")
    })
    @PostMapping("/dispatch")
    public ResponseEntity<List<InventoryStockResponse>> dispatchStock(
            @Valid @RequestBody InventoryStockRequest request, @AuthenticationPrincipal Jwt jwt) {

        Employee employee = employeeDAO.findByEmail(jwt.getSubject());
        if (employee == null){
            throw new EmployeeNotFoundException("Employee not found");
        }

        List<InventoryStockResponse> updated = inventoryService.dispatchStock(
                request.getProductId(),
                request.getQuantity(),
                employee.getId(),
                request.getLocationId()
        );

        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Transfer stock", description = "Moves stock between source and destination locations and returns updated stock records")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock transferred successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid transfer request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Product, employee, or location not found"),
            @ApiResponse(responseCode = "409", description = "Insufficient stock or invalid transfer")
    })
    @PostMapping("/transfer")
    public ResponseEntity<List<InventoryStockResponse>> transferStock(
            @Valid @RequestBody InventoryTransferRequest request, @AuthenticationPrincipal Jwt jwt) {

        Employee employee = employeeDAO.findByEmail(jwt.getSubject());
        if (employee == null){
            throw new EmployeeNotFoundException("Employee not found");
        }

        List<InventoryStockResponse> updated = inventoryService.moveProduct(
                request.getProductId(),
                request.getQuantity(),
                employee.getId(),
                request.getSourceLocationId(),
                request.getDestinationLocationId()
        );

        return ResponseEntity.ok(updated);
    }

}
