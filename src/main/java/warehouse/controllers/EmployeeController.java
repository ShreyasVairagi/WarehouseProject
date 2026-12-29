package warehouse.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.EmployeeCreateRequest;
import warehouse.dto.EmployeeRequest;
import warehouse.dto.EmployeeResponse;
import warehouse.dto.EmployeeUpdateRequest;
import warehouse.security.EmailNormalizer;
import warehouse.services.EmployeeService;
import warehouse.model.Employee;

import java.net.URI;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/employees")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Employees", description = "Endpoints for managing warehouse employee accounts")
public class EmployeeController {
    private final EmployeeService employeeService;
    private final PasswordEncoder passwordEncoder;


    public EmployeeController(EmployeeService employeeService, PasswordEncoder passwordEncoder) {
        this.employeeService = employeeService;
        this.passwordEncoder = passwordEncoder;
    }

    @Operation(summary = "Get all employees", description = "Returns all warehouse employees")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employees retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @GetMapping
    public List<EmployeeResponse> getAllEmployees() {
        return employeeService.viewAllEmployees();
    }

    @Operation(summary = "Get employee by ID", description = "Returns a single employee by their ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee found"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    @GetMapping("/{id}")
    public EmployeeResponse getSingleEmployee(@PathVariable int id) {
        return employeeService.findEmployee(id);
    }

    @Operation(
            summary = "Create employee",
            description = "Creates a new employee account with a BCrypt-hashed password and returns its Location header"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Employee created"),
            @ApiResponse(responseCode = "400", description = "Invalid employee request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "409", description = "Employee with this email already exists")
    })
    @PostMapping
    public ResponseEntity<EmployeeResponse> addEmployee(
            @Valid @RequestBody EmployeeCreateRequest request
    ) {
        String normalizedEmail = EmailNormalizer.normalize(request.getEmail());
        String passwordHash = passwordEncoder.encode(request.getPassword());

        Employee employee = new Employee(
                request.getName(),
                normalizedEmail,
                request.getPhone(),
                request.getAddress(),
                request.getRole(),
                passwordHash
        );

        EmployeeResponse created = employeeService.addEmployee(employee);
        URI location = URI.create("/api/employees/" + created.getId());

        return ResponseEntity
                .created(location)
                .body(created);
    }

    @Operation(
            summary = "Update employee",
            description = "Updates an existing employee profile"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee updated"),
            @ApiResponse(responseCode = "400", description = "Invalid employee request"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Employee not found"),
            @ApiResponse(responseCode = "409", description = "Employee with this email already exists")
    })
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable int id,
            @Valid @RequestBody EmployeeUpdateRequest request
    ) {
        String normalizedEmail = EmailNormalizer.normalize(request.getEmail());

        Employee updated = new Employee(
                id,
                request.getName(),
                normalizedEmail,
                request.getPhone(),
                request.getAddress(),
                request.getRole()
        );

        EmployeeResponse response = employeeService.updateEmployee(updated);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete employee", description = "Deletes an employee by their ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Employee deleted"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Employee not found"),
            @ApiResponse(responseCode = "409", description = "Employee cannot be deleted due to existing references")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable int id) {
        employeeService.removeEmployee(id);
        return ResponseEntity.noContent().build();
    }
}