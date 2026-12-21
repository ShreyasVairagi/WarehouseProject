package warehouse.dao;

import org.springframework.stereotype.Repository;
import warehouse.model.Employee;
import warehouse.model.Product;
import warehouse.model.Transaction;
import warehouse.model.TransactionType;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TransactionDAO {

    private final DataSource dataSource;

    public TransactionDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // ADD
    public boolean add(Transaction transaction) {
        String query = "INSERT INTO Transaction (productid, product_name, employeeid, type, quantity, date, time) VALUES (?, ?, ?, ?, ?, ?, ?);";
        try (Connection con = dataSource.getConnection();
             PreparedStatement pstmt = con.prepareStatement(query)) {

            Product product = transaction.getProduct();
            pstmt.setInt(1, product.getId());
            pstmt.setString(2, transaction.getProductName());
            pstmt.setInt(3, transaction.getEmployee().getId());
            pstmt.setString(4, transaction.getType().name());
            pstmt.setInt(5, transaction.getQuantity());
            pstmt.setObject(6, transaction.getDate());
            pstmt.setObject(7, transaction.getTime());

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // READ ALL
    public List<Transaction> viewAllTransactions() {
        List<Transaction> transactions = new ArrayList<>();
        String query = "SELECT * FROM Transaction";
        try (Connection con = dataSource.getConnection();
             PreparedStatement stmt = con.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int productId = rs.getInt("productid");
                Product product = rs.wasNull() ? null : new Product(productId);
                String productName = rs.getString("product_name");
                Employee employee = new Employee(rs.getInt("employeeid"));

                Transaction transaction = new Transaction(
                        rs.getInt("transactionid"),
                        product,
                        productName,
                        employee,
                        rs.getInt("quantity"),
                        TransactionType.valueOf(rs.getString("type").toUpperCase()),
                        rs.getDate("date").toLocalDate(),
                        rs.getTime("time").toLocalTime()
                );

                transactions.add(transaction);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return transactions;
    }

    public List<Transaction> getProductTransactionHistory(int productId) {
        List<Transaction> transactions = new ArrayList<>();
        String query = "SELECT * FROM Transaction WHERE productid = ?";

        try (Connection con = dataSource.getConnection();
             PreparedStatement pstmt = con.prepareStatement(query)) {

            pstmt.setInt(1, productId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int dbProductId = rs.getInt("productid");
                    Product product = rs.wasNull() ? null : new Product(dbProductId);
                    String productName = rs.getString("product_name");
                    Employee employee = new Employee(rs.getInt("employeeid"));

                    Transaction transaction = new Transaction(
                            rs.getInt("transactionid"),
                            product,
                            productName,
                            employee,
                            rs.getInt("quantity"),
                            TransactionType.valueOf(rs.getString("type").toUpperCase()),
                            rs.getDate("date").toLocalDate(),
                            rs.getTime("time").toLocalTime()
                    );

                    transactions.add(transaction);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return transactions;
    }

    // UPDATE
    public boolean update(Transaction transaction) {
        String query = "UPDATE Transaction SET productid = ?, employeeid = ?, quantity = ?, type = ?, date = ?, time = ? WHERE transactionid = ?;";
        try (Connection con = dataSource.getConnection();
             PreparedStatement pstmt = con.prepareStatement(query)) {

            pstmt.setInt(1, transaction.getProduct().getId());
            pstmt.setInt(2, transaction.getEmployee().getId());
            pstmt.setInt(3, transaction.getQuantity());
            pstmt.setString(4, transaction.getType().name());
            pstmt.setObject(5, transaction.getDate());
            pstmt.setObject(6, transaction.getTime());
            pstmt.setInt(7, transaction.getId());

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // DELETE
    public boolean delete(int id) {
        String query = "DELETE FROM Transaction WHERE transactionid = ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement pstmt = con.prepareStatement(query)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}