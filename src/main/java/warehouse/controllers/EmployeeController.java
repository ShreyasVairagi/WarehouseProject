package warehouse.controllers;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import warehouse.dto.EmployeeRequest;
import warehouse.dto.EmployeeResponse;
import warehouse.services.EmployeeService;
import warehouse.model.Employee;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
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
            @Valid @RequestBody EmployeeRequest employeeRequest
    ) {
        Employee employee = new Employee(
                employeeRequest.getName(),
                employeeRequest.getEmail(),
                employeeRequest.getPhone(),
                employeeRequest.getAddress(),
                employeeRequest.getRole()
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
            @Valid @RequestBody EmployeeRequest employeeRequest
    ) {
        Employee employee = new Employee(
                id,
                employeeRequest.getName(),
                employeeRequest.getEmail(),
                employeeRequest.getPhone(),
                employeeRequest.getAddress(),
                employeeRequest.getRole()
        );

        EmployeeResponse updated = employeeService.updateEmployee(employee);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable int id) {
        employeeService.removeEmployee(id);
        return ResponseEntity.noContent().build();
    }
}