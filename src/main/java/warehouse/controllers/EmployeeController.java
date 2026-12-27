package warehouse.controllers;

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

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService employeeService;
    private final PasswordEncoder passwordEncoder;


    public EmployeeController(EmployeeService employeeService, PasswordEncoder passwordEncoder) {
        this.employeeService = employeeService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<EmployeeResponse> getAllEmployees() {
        return employeeService.viewAllEmployees();
    }

    @GetMapping("/{id}")
    public EmployeeResponse getSingleEmployee(@PathVariable int id) {
        return employeeService.findEmployee(id);
    }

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

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable int id) {
        employeeService.removeEmployee(id);
        return ResponseEntity.noContent().build();
    }
}