package warehouse.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import warehouse.model.Supplier;

import java.sql.*;
import java.util.List;

@Repository
public class SupplierDAO {

    private final JdbcTemplate jdbcTemplate;

    public SupplierDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    
    //CRUD

    // Add Supplier
    public int add(Supplier supplier) {
        String sql = "INSERT INTO supplier (name, phone, email, address) " +
                "VALUES (?, ?, ?, ?) RETURNING supplierid";

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                supplier.getName(),
                supplier.getPhone(),
                supplier.getEmail(),
                supplier.getAddress()
        );
    }

    private static final RowMapper<Supplier> SUPPLIER_ROW_MAPPER = (rs, rowNum) -> new Supplier(
            rs.getInt("supplierid"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("phone"),
            rs.getString("address")
    );

    // Read Supplier data
    public List<Supplier> viewAll() {
        String sql = "SELECT supplierid, name, phone, email, address FROM supplier";
        return jdbcTemplate.query(sql, SUPPLIER_ROW_MAPPER);
    }

    public Supplier findSingleSupplier(int id) {
        String sql = "SELECT supplierid, name, phone, email, address FROM supplier WHERE supplierid = ?";
        List<Supplier> results = jdbcTemplate.query(sql, SUPPLIER_ROW_MAPPER, id);
        return results.isEmpty() ? null : results.get(0);
    }

    //Update Info
    public int update(Supplier supplier) {
        String sql = "UPDATE supplier SET name = ?, phone = ?, email = ?, address = ? " +
                "WHERE supplierid = ? RETURNING supplierid";

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                supplier.getName(),
                supplier.getPhone(),
                supplier.getEmail(),
                supplier.getAddress(),
                supplier.getId()
        );
    }


    public boolean delete(int id){
        String query = "DELETE FROM Supplier WHERE supplierid = ? ";
        return jdbcTemplate.update(query, id) > 0;
    }


}
