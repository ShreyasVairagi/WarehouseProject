package warehouse.controllers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import warehouse.model.Role;
import warehouse.model.TransactionType;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private int testSupplierId;
    private int testEmployeeId;
    private int otherEmployeeId;
    private int testProductId;
    private int otherProductId;
    private int testTransactionId;
    private int otherTransactionId;

    @BeforeEach
    void setUp() {
        cleanupTestData();

        Integer supplierId = jdbcTemplate.queryForObject(
                """
                INSERT INTO supplier (name, phone, email, address)
                VALUES (?, ?, ?, ?)
                RETURNING supplierid
                """,
                Integer.class,
                "Test Tx Supplier",
                "01160000000",
                "test.tx.supplier@example.com",
                "1 Tx Way"
        );
        testSupplierId = assertNotNullOrThrow(supplierId, "supplierid");

        Integer empId = jdbcTemplate.queryForObject(
                """
                INSERT INTO employee (name, email, phone, address, role, password_hash)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING employeeid
                """,
                Integer.class,
                "Test Tx Employee",
                "test.tx.emp1@example.com",
                "01160000001",
                "2 Tx Way",
                Role.ADMIN.name(),
                passwordEncoder.encode("test-password")
        );
        testEmployeeId = assertNotNullOrThrow(empId, "employeeid");

        Integer emp2Id = jdbcTemplate.queryForObject(
                """
                INSERT INTO employee (name, email, phone, address, role, password_hash)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING employeeid
                """,
                Integer.class,
                "Test Tx Employee Two",
                "test.tx.emp2@example.com",
                "01160000002",
                "3 Tx Way",
                Role.values()[0].name(),
                passwordEncoder.encode("test-password")
        );
        otherEmployeeId = assertNotNullOrThrow(emp2Id, "otherEmployeeId");

        Integer prodId = jdbcTemplate.queryForObject(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING productid
                """,
                Integer.class,
                "Test Tx Product One",
                "Transaction test item 1",
                10.00,
                20.00,
                5,
                testSupplierId
        );
        testProductId = assertNotNullOrThrow(prodId, "productid");

        Integer prod2Id = jdbcTemplate.queryForObject(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING productid
                """,
                Integer.class,
                "Test Tx Product Two",
                "Transaction test item 2",
                15.00,
                25.00,
                3,
                testSupplierId
        );
        otherProductId = assertNotNullOrThrow(prod2Id, "otherProductId");

        Integer tx1Id = jdbcTemplate.queryForObject(
                """
                INSERT INTO "transaction" (productid, employeeid, type, quantity, date, time, product_name)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING transactionid
                """,
                Integer.class,
                testProductId,
                testEmployeeId,
                TransactionType.IN.name(),
                12,
                LocalDate.now(),
                LocalTime.now(),
                "Test Tx Product One"
        );
        testTransactionId = assertNotNullOrThrow(tx1Id, "transactionid");

        Integer tx2Id = jdbcTemplate.queryForObject(
                """
                INSERT INTO "transaction" (productid, employeeid, type, quantity, date, time, product_name)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING transactionid
                """,
                Integer.class,
                otherProductId,
                otherEmployeeId,
                TransactionType.OUT.name(),
                4,
                LocalDate.now(),
                LocalTime.now(),
                "Test Tx Product Two"
        );
        otherTransactionId = assertNotNullOrThrow(tx2Id, "otherTransactionId");
    }

    @AfterEach
    void tearDown() {
        cleanupTestData();
    }

    private void cleanupTestData() {
        jdbcTemplate.update(
                """
                DELETE FROM "transaction"
                WHERE employeeid IN (
                    SELECT employeeid FROM employee WHERE email LIKE 'test.tx.%@example.com'
                )
                   OR productid IN (
                    SELECT productid FROM product
                    WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email = 'test.tx.supplier@example.com')
                )
                """
        );
        jdbcTemplate.update(
                """
                DELETE FROM product
                WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email = 'test.tx.supplier@example.com')
                """
        );
        jdbcTemplate.update("DELETE FROM employee WHERE email LIKE 'test.tx.%@example.com'");
        jdbcTemplate.update("DELETE FROM supplier WHERE email = 'test.tx.supplier@example.com'");
    }

    @Test
    void getAllTransactions_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/transactions"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(testTransactionId)))
                .andExpect(jsonPath("$[*].id", hasItem(otherTransactionId)));
    }

    @Test
    void getTransactionById_returnsExpectedTransaction() throws Exception {
        mockMvc.perform(get("/api/transactions/{id}", testTransactionId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testTransactionId))
                .andExpect(jsonPath("$.productId").value(testProductId))
                .andExpect(jsonPath("$.employeeId").value(testEmployeeId))
                .andExpect(jsonPath("$.type").value(TransactionType.IN.name()))
                .andExpect(jsonPath("$.quantity").value(12));
    }

    @Test
    void getTransactionById_whenNotFound_returns404() throws Exception {
        int missingId = missingTransactionId();

        mockMvc.perform(get("/api/transactions/{id}", missingId))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    void getTransactionsByProduct_returnsMatchingTransactions() throws Exception {
        mockMvc.perform(get("/api/transactions/product/{productId}", testProductId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(testTransactionId)))
                .andExpect(jsonPath("$[*].productId", everyItem(is(testProductId))));
    }

    @Test
    void getTransactionsByEmployee_returnsMatchingTransactions() throws Exception {
        mockMvc.perform(get("/api/transactions/employee/{employeeId}", testEmployeeId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(testTransactionId)))
                .andExpect(jsonPath("$[*].employeeId", everyItem(is(testEmployeeId))));
    }

    private int missingTransactionId() {
        Integer id = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(MAX(transactionid), 0) + 99999
                FROM "transaction"
                """,
                Integer.class
        );
        return id != null ? id : 99999;
    }

    private static int assertNotNullOrThrow(Integer value, String label) {
        assertNotNull(value, label + " should not be null");
        return value;
    }
}