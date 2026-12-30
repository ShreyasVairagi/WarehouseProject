package warehouse.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import warehouse.model.Employee;
import warehouse.model.Role;

import java.util.List;

@Repository
public class EmployeeDAO {

    private final JdbcTemplate jdbcTemplate;

    public EmployeeDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // CRUD

    // Add
    public int add(Employee employee) {
        String sql = "INSERT INTO employee (name, email, phone, address, role, password_hash) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING employeeid";

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                employee.getName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getAddress(),
                employee.getRole().name(),
                employee.getPasswordHash()
        );
    }

    private static final RowMapper<Employee> EMPLOYEE_ROW_MAPPER = (rs, rowNum) -> new Employee(
            rs.getInt("employeeid"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("phone"),
            rs.getString("address"),
            Role.valueOf(rs.getString("role").toUpperCase()),
            rs.getString("password_hash")
    );

    private static final RowMapper<Employee> EMPLOYEE_PUBLIC_ROW_MAPPER = (rs, rowNum) -> new Employee(
            rs.getInt("employeeid"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("phone"),
            rs.getString("address"),
            Role.valueOf(rs.getString("role").toUpperCase())
    );

    // Read
    public List<Employee> viewAll() {
        String sql = "SELECT employeeid, name, email, phone, address, role FROM employee";
        return jdbcTemplate.query(sql, EMPLOYEE_PUBLIC_ROW_MAPPER);
    }

    public Employee findSingleEmployee(int id) {
        String sql = "SELECT employeeid, name, email, phone, address, role " +
                "FROM employee WHERE employeeid = ?";
        List<Employee> results = jdbcTemplate.query(sql, EMPLOYEE_PUBLIC_ROW_MAPPER, id);
        return results.isEmpty() ? null : results.get(0);
    }

    public Employee findByEmail(String email) {
        String sql = "SELECT employeeid, name, email, phone, address, role, password_hash " +
                "FROM employee WHERE LOWER(email) = LOWER(?)";
        List<Employee> results = jdbcTemplate.query(sql, EMPLOYEE_ROW_MAPPER, email);
        return results.isEmpty() ? null : results.get(0);
    }

    // Update
    public int update(Employee employee) {
        String sql = "UPDATE employee SET name = ?, email = ?, phone = ?, address = ?, role = ? " +
                "WHERE employeeid = ? RETURNING employeeid";

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                employee.getName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getAddress(),
                employee.getRole().name(),
                employee.getId()
        );
    }

    public boolean updatePasswordHash(int id, String passwordHash) {
        String sql = "UPDATE employee SET password_hash = ? WHERE employeeid = ?";
        return jdbcTemplate.update(sql, passwordHash, id) > 0;
    }

    public boolean delete(int id) {
        String query = "DELETE FROM employee WHERE employeeid = ?";
        return jdbcTemplate.update(query, id) > 0;
    }
}