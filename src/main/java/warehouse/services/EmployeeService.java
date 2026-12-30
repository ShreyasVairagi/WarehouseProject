package warehouse.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import warehouse.dao.EmployeeDAO;
import warehouse.dao.TransactionDAO;
import warehouse.dto.EmployeeResponse;
import warehouse.exceptions.EmployeeDeletionConflictException;
import warehouse.exceptions.EmployeeNotFoundException;
import warehouse.model.Employee;

import java.util.ArrayList;
import java.util.List;

@Service
public class EmployeeService {
    private final EmployeeDAO employeeDAO;
    private final TransactionDAO transactionDAO;
    private final PasswordEncoder passwordEncoder;

    public EmployeeService(EmployeeDAO employeeDAO, TransactionDAO transactionDAO, PasswordEncoder passwordEncoder) {
        this.employeeDAO = employeeDAO;
        this.transactionDAO = transactionDAO;
        this.passwordEncoder = passwordEncoder;
    }

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private EmployeeResponse mapToResponse(Employee employee) {
        if (employee == null) {
            throw new EmployeeNotFoundException("Employee cannot be null.");
        }

        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getAddress(),
                employee.getRole()
        );
    }

    public List<EmployeeResponse> viewAllEmployees() {
        List<Employee> employees = employeeDAO.viewAll();
        List<EmployeeResponse> responses = new ArrayList<>();

        for (Employee employee : employees) {
            responses.add(mapToResponse(employee));
        }

        return responses;
    }

    public EmployeeResponse findEmployee(int employeeId) {
        Employee employee = employeeDAO.findSingleEmployee(employeeId);
        if (employee == null) {
            throw new EmployeeNotFoundException("Employee with ID " + employeeId + " not found.");
        }

        return mapToResponse(employee);
    }

    public EmployeeResponse addEmployee(Employee employee) {
        if (employee == null) {
            log.warn("Attempted to create employee with null input");
            throw new IllegalArgumentException("Employee cannot be null.");
        }
        int generatedID = employeeDAO.add(employee);
        log.info("Created employee ID {} ('{}') with role {}",
                generatedID, employee.getName(), employee.getRole());
        return new EmployeeResponse(
                generatedID,
                employee.getName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getAddress(),
                employee.getRole()
        );
    }

    public EmployeeResponse updateEmployee(Employee updatedEmployee) {
        if (updatedEmployee == null) {
            log.warn("Attempted to update employee with null input");
            throw new IllegalArgumentException("Employee cannot be null.");
        }
        Employee existing = employeeDAO.findSingleEmployee(updatedEmployee.getId());
        if (existing == null) {
            log.warn("Employee with ID {} not found during update", updatedEmployee.getId());
            throw new EmployeeNotFoundException("Employee with ID " + updatedEmployee.getId() + " not found.");
        }
        int updatedId = employeeDAO.update(updatedEmployee);
        log.info("Updated employee ID {} ('{}') with role {}",
                updatedId, updatedEmployee.getName(), updatedEmployee.getRole());
        return new EmployeeResponse(
                updatedId,
                updatedEmployee.getName(),
                updatedEmployee.getEmail(),
                updatedEmployee.getPhone(),
                updatedEmployee.getAddress(),
                updatedEmployee.getRole()
        );
    }

    @Transactional
    public void removeEmployee(int id) {
        Employee existing = employeeDAO.findSingleEmployee(id);
        if (existing == null) {
            log.warn("Employee with ID {} not found during delete", id);
            throw new EmployeeNotFoundException("Employee with ID " + id + " not found.");
        }

        int transactionCount = transactionDAO.countByEmployeeId(id); // or your existing DAO method
        if (transactionCount > 0) {
            log.warn("Cannot delete employee ID {} ('{}'): {} transaction(s) still reference it",
                    id, existing.getName(), transactionCount);
            throw new EmployeeDeletionConflictException(
                    "Cannot delete employee with ID " + id +
                            " because " + transactionCount + " transaction(s) still reference it."
            );
        }

        boolean success = employeeDAO.delete(id);
        if (!success) {
            log.warn("Failed to remove employee ID {} ('{}')", id, existing.getName());
            throw new EmployeeDeletionConflictException("Failed to remove employee with ID " + id + ".");
        }

        log.info("Deleted employee ID {} ('{}')", id, existing.getName());
    }
}