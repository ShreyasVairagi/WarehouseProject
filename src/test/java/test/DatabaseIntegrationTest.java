package test;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import warehouse.dao.InventoryStockDAO;
import warehouse.dao.ProductDAO;
import warehouse.dao.TransactionDAO;
import warehouse.model.*;
import warehouse.WarehouseApplication;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;



@SpringBootTest(classes = WarehouseApplication.class)
@ActiveProfiles("test")
class DatabaseIntegrationTest {

    // Shared test fixture IDs available to all tests
    private int testSupplierId;
    private int testProductId;
    private int testEmployeeId;
    private final String testLocationId = "A1-1-1";

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ProductDAO productDAO;

    @Autowired
    private InventoryStockDAO stockDAO;

    @Autowired
    private TransactionDAO transactionDAO;

    @BeforeEach
    void setUpTestData() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            String truncateSql = "TRUNCATE TABLE product_location, transaction, product, storage_location, supplier, employee RESTART IDENTITY CASCADE;";
            stmt.executeUpdate(truncateSql);

        } catch (Exception e) {
            e.printStackTrace();
            fail("Failed to clean database: " + e.getMessage());
        }

        testSupplierId = insertDummySupplier();



        Supplier supplier = new Supplier(testSupplierId);
        Product defaultProduct = new Product(0, "Test Smartphone", "Standard test mobile phone", 500.00, 700.00, 5, supplier);
        productDAO.addProduct(defaultProduct);
        testProductId = getLatestProductId();

        testEmployeeId = insertDummyEmployee();

        insertDummyLocation(testLocationId);

    }

    // TESTS

//    @Test
//    void testAddProduct() {
//        Supplier supplier = new Supplier(testSupplierId, "Test Supplier");
//        Product newProduct = new Product("Laptop", "15-inch gaming laptop", 850.00, 1000.00, 5, supplier);
//
//        int returnedId = productDAO.addProduct(newProduct);
//
//        assertTrue(returnedId > 0, "Expected generated product ID to be greater than 0");
//        assertEquals(returnedId, newProduct.getId());
//    }

    @Test
    void testViewAllProducts() {
        List<Product> products = productDAO.viewAllProducts();

        assertEquals(1, products.size(), "Database should contain exactly one default product");

        Product fetchedProduct = products.get(0);
        assertEquals("Test Smartphone", fetchedProduct.getName());
        assertEquals(500.00, fetchedProduct.getBuyPrice());
    }

    @Test
    void testFindProduct() {
        Product foundProduct = productDAO.findSingleProduct(testProductId);

        assertNotNull(foundProduct, "Product should be found in the database");
        assertEquals(testProductId, foundProduct.getId());
        assertEquals("Test Smartphone", foundProduct.getName());
        assertEquals("Standard test mobile phone", foundProduct.getDescription());
        assertEquals(500.00, foundProduct.getBuyPrice());
        assertNotNull(foundProduct.getSupplier());
        assertEquals(testSupplierId, foundProduct.getSupplier().getId());
    }

    @Test
    void testUpdateQuantity() {

        // Add initial stock using our shared product and location
        stockDAO.addProductToLocation(testProductId, testLocationId, 10);

        boolean isUpdated = stockDAO.updateQuantity(testProductId, testLocationId, 5);

        assertTrue(isUpdated, "Stock quantity update should succeed");

        int finalQuantity = stockDAO.getQuantityForProductAndLocation(testProductId, testLocationId);
        assertEquals(15, finalQuantity, "Quantity should be updated to 15");
    }

    @Test
    void testRemoveLocation() {

        stockDAO.addProductToLocation(testProductId, testLocationId, 10);
        assertEquals(10, stockDAO.getQuantityForProductAndLocation(testProductId, testLocationId));

        boolean isRemoved = stockDAO.removeLocation(testProductId, testLocationId);

        assertTrue(isRemoved, "Location removal should return true");
        assertEquals(0, stockDAO.getQuantityForProductAndLocation(testProductId, testLocationId), "Success");
    }

//    @Test
//    void testAddTransaction() {
//        Product product = new Product(testProductId);
//        Employee employee = new Employee(testEmployeeId);
//
//        Transaction transaction = new Transaction(
//                0,
//                product,
//                product.getName(),
//                employee,
//                10,
//                TransactionType.IN,
//                java.time.LocalDate.now(),
//                java.time.LocalTime.now()
//        );
//
//        boolean isAdded = transactionDAO.add(transaction);
//
//        assertTrue(isAdded, "Success");
//
//        List<Transaction> history = transactionDAO.getProductTransactionHistory(testProductId);
//        assertEquals(1, history.size(), "Product transaction history should contain 1 record");
//        assertEquals(10, history.get(0).getQuantity());
//        assertEquals(TransactionType.IN, history.get(0).getType());
//    }

    // HELPERS

    private int insertDummySupplier() {
        String sql = "INSERT INTO Supplier (name, phone, email, address) VALUES ('Ruthland Plastics LTD', '09876543212', 'ruthlandplastics@gmail.com', '123 somewhere ROAD LE1 2AB') RETURNING supplierid;";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            fail("Failed dummy supplier: " + e.getMessage());
        }
        return -1;
    }

    private int getLatestProductId() {
        String sql = "SELECT MAX(productid) FROM product;";
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            fail("Failed: " + e.getMessage());
        }
        return -1;
    }

    private void insertDummyLocation(String locationId) {
        String sql = "INSERT INTO storage_location (locationid, aisle, shelf, bin, capacity) VALUES (?, 1, 'A', 1, 100) ON CONFLICT DO NOTHING;";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, locationId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            fail("Failed dummy location: " + e.getMessage());
        }
    }

    private int insertDummyEmployee() {
        String sql = "INSERT INTO employee (name, role, email, phone) VALUES ('Shreyas Vaidya', 'Manager', 'shreyas@warehouse.com', '07123456789') RETURNING employeeid;";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            fail("Failed dummy employee: " + e.getMessage());
        }
        return -1;
    }
}