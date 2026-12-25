package warehouse.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import warehouse.model.Employee;
import warehouse.model.Product;
import warehouse.model.Transaction;
import warehouse.model.TransactionType;

import java.sql.Date;
import java.sql.Time;
import java.util.List;

@Repository
public class TransactionDAO {

    private final JdbcTemplate jdbcTemplate;

    public TransactionDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<Transaction> TRANSACTION_ROW_MAPPER = (rs, rowNum) -> {
        int rawProductId = rs.getInt("productid");
        Product product = rs.wasNull() ? null : new Product(rawProductId);
        String productName = rs.getString("product_name");
        Employee employee = new Employee(rs.getInt("employeeid"));

        Date date = rs.getDate("date");
        Time time = rs.getTime("time");

        return new Transaction(
                rs.getInt("transactionid"),
                product,
                productName,
                employee,
                rs.getInt("quantity"),
                TransactionType.valueOf(rs.getString("type").toUpperCase()),
                date != null ? date.toLocalDate() : null,
                time != null ? time.toLocalTime() : null
        );
    };

    // ADD
    public boolean add(Transaction transaction) {
        String sql = """
                INSERT INTO "transaction" (productid, product_name, employeeid, type, quantity, date, time)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        Integer productId = transaction.getProduct() != null ? transaction.getProduct().getId() : null;
        int employeeId = transaction.getEmployee().getId();

        int rows = jdbcTemplate.update(
                sql,
                productId,
                transaction.getProductName(),
                employeeId,
                transaction.getType().name(),
                transaction.getQuantity(),
                transaction.getDate(),
                transaction.getTime()
        );
        return rows > 0;
    }

    // READ ALL
    public List<Transaction> viewAllTransactions() {
        String sql = """
                SELECT transactionid, productid, product_name, employeeid, type, quantity, date, time
                FROM "transaction"
                ORDER BY transactionid DESC
                """;
        return jdbcTemplate.query(sql, TRANSACTION_ROW_MAPPER);
    }

    public List<Transaction> getProductTransactionHistory(int productId) {
        String sql = """
                SELECT transactionid, productid, product_name, employeeid, type, quantity, date, time
                FROM "transaction"
                WHERE productid = ?
                ORDER BY transactionid DESC
                """;
        return jdbcTemplate.query(sql, TRANSACTION_ROW_MAPPER, productId);
    }

    // UPDATE
    public boolean update(Transaction transaction) {
        String sql = """
                UPDATE "transaction"
                SET productid = ?, employeeid = ?, quantity = ?, type = ?, date = ?, time = ?
                WHERE transactionid = ?
                """;

        Integer productId = transaction.getProduct() != null ? transaction.getProduct().getId() : null;
        int rows = jdbcTemplate.update(
                sql,
                productId,
                transaction.getEmployee().getId(),
                transaction.getQuantity(),
                transaction.getType().name(),
                transaction.getDate(),
                transaction.getTime(),
                transaction.getId()
        );
        return rows > 0;
    }

    // DELETE
    public boolean delete(int id) {
        String sql = """
                DELETE FROM "transaction"
                WHERE transactionid = ?
                """;
        return jdbcTemplate.update(sql, id) > 0;
    }

    public Transaction findById(int id) {
        String sql = """
            SELECT transactionid, productid, product_name, employeeid, type, quantity, date, time
            FROM "transaction"
            WHERE transactionid = ?
            """;
        List<Transaction> results = jdbcTemplate.query(sql, TRANSACTION_ROW_MAPPER, id);
        return results.isEmpty() ? null : results.get(0);
    }

    public List<Transaction> getEmployeeTransactionHistory(int employeeId) {
        String sql = """
            SELECT transactionid, productid, product_name, employeeid, type, quantity, date, time
            FROM "transaction"
            WHERE employeeid = ?
            ORDER BY transactionid DESC
            """;
        return jdbcTemplate.query(sql, TRANSACTION_ROW_MAPPER, employeeId);
    }

    public int countByEmployeeId(int employeeId) {
        String sql = """
            SELECT COUNT(*)
            FROM "transaction"
            WHERE employeeid = ?
            """;
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, employeeId);
        return count != null ? count : 0;
    }
}