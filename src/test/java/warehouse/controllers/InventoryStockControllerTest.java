package warehouse.controllers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import warehouse.model.Role;

import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventoryStockControllerTest {

    private static final String TEST_EMPLOYEE_EMAIL = "test.tx.emp1@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String sourceLocationId;
    private String destLocationId;
    private String occupiedLocationId;
    private int testSupplierId;
    private int testProductId;
    private int lowStockProductId;

    @BeforeEach
    void setUp() {
        cleanupTestData();

        List<String> locationIds = jdbcTemplate.queryForList(
                """
                SELECT sl.locationid
                FROM storage_location sl
                LEFT JOIN (
                    SELECT locationid, COALESCE(SUM(quantity), 0) AS used_qty
                    FROM product_location
                    GROUP BY locationid
                ) pl ON pl.locationid = sl.locationid
                ORDER BY COALESCE(pl.used_qty, 0) ASC, (sl.capacity - COALESCE(pl.used_qty, 0)) DESC, sl.locationid
                LIMIT 3
                """,
                String.class
        );

        if (locationIds.size() < 3) {
            throw new IllegalStateException("Need at least 3 existing rows in storage_location.");
        }
        sourceLocationId = locationIds.get(0);
        destLocationId = locationIds.get(1);
        occupiedLocationId = locationIds.get(2);

        Integer supplierId = jdbcTemplate.queryForObject(
                """
                INSERT INTO supplier (name, phone, email, address)
                VALUES (?, ?, ?, ?)
                RETURNING supplierid
                """,
                Integer.class,
                "Test Inv Supplier",
                "01160000000",
                "test.inv.supplier@example.com",
                "1 Test Way"
        );
        testSupplierId = assertNotNullOrThrow(supplierId, "supplierid");

        jdbcTemplate.update(
                """
                INSERT INTO employee (name, email, phone, address, role, password_hash)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                "Test Tx Employee",
                TEST_EMPLOYEE_EMAIL,
                "01160000001",
                "2 Tx Way",
                Role.values()[0].name(),
                "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
        );

        Integer productId = jdbcTemplate.queryForObject(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING productid
                """,
                Integer.class,
                "Test Inv Product",
                "Stock test item",
                10.00,
                20.00,
                5,
                testSupplierId
        );
        testProductId = assertNotNullOrThrow(productId, "productid");

        Integer lowId = jdbcTemplate.queryForObject(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING productid
                """,
                Integer.class,
                "Test Low Stock Product",
                "Below minimum stock",
                5.00,
                12.00,
                10,
                testSupplierId
        );
        lowStockProductId = assertNotNullOrThrow(lowId, "lowStockProductId");

        // Keep destLocationId empty for happy-path transfer; occupy occupiedLocationId for conflict test.
        jdbcTemplate.update(
                """
                INSERT INTO product_location (product_id, locationid, quantity)
                VALUES (?, ?, ?), (?, ?, ?)
                """,
                testProductId, sourceLocationId, 40,
                lowStockProductId, occupiedLocationId, 2
        );
    }

    @AfterEach
    void tearDown() {
        cleanupTestData();
    }

    private void cleanupTestData() {
        jdbcTemplate.update(
                """
                DELETE FROM "transaction"
                WHERE employeeid IN (SELECT employeeid FROM employee WHERE email IN (?, 'test.inv.employee@example.com'))
                   OR productid IN (
                       SELECT productid FROM product
                       WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email = 'test.inv.supplier@example.com')
                   )
                """,
                TEST_EMPLOYEE_EMAIL
        );
        jdbcTemplate.update(
                """
                DELETE FROM product_location
                WHERE product_id IN (
                    SELECT productid FROM product
                    WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email = 'test.inv.supplier@example.com')
                )
                """
        );
        jdbcTemplate.update(
                """
                DELETE FROM product
                WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email = 'test.inv.supplier@example.com')
                """
        );
        jdbcTemplate.update(
                "DELETE FROM employee WHERE email = ?",
                TEST_EMPLOYEE_EMAIL
        );
        jdbcTemplate.update("DELETE FROM supplier WHERE email = 'test.inv.supplier@example.com'");
    }

    @Test
    void getAllInventory_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/inventory/").with(jwtAuth()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].productId", hasItem(testProductId)));
    }

    @Test
    void getInventoryByProduct_returnsExpectedStock() throws Exception {
        mockMvc.perform(get("/api/inventory/product/{id}", testProductId).with(jwtAuth()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(testProductId))
                .andExpect(jsonPath("$[0].locationId").value(sourceLocationId))
                .andExpect(jsonPath("$[0].quantity").value(40));
    }

    @Test
    void getLowStock_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/inventory/low-stock").with(jwtAuth()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].productId", hasItem(lowStockProductId)));
    }

    @Test
    void receiveStock_increasesInventory() throws Exception {
        int initialQty = getQuantity(testProductId, sourceLocationId);
        int addQty = 15;

        String body = """
                {
                  "productId": %d,
                  "quantity": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, addQty, sourceLocationId);

        mockMvc.perform(post("/api/inventory/receive")
                        .with(jwtAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.locationId == '%s')].quantity".formatted(sourceLocationId))
                        .value(initialQty + addQty));

        assertEquals(initialQty + addQty, getQuantity(testProductId, sourceLocationId));
    }

    @Test
    void dispatchStock_decreasesInventory() throws Exception {
        int initialTotal = getTotalQuantityForProduct(testProductId);
        int dispatchQty = 10;

        String body = """
                {
                  "productId": %d,
                  "quantity": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, dispatchQty, sourceLocationId);

        mockMvc.perform(post("/api/inventory/dispatch")
                        .with(jwtAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isOk());

        int afterTotal = getTotalQuantityForProduct(testProductId);
        assertEquals(initialTotal - dispatchQty, afterTotal);
        assertTrue(afterTotal >= 0);
    }

    @Test
    void dispatchStock_withInsufficientQuantity_returns400() throws Exception {
        int initialTotal = getTotalQuantityForProduct(testProductId);
        int excessiveQty = initialTotal + 50;

        String body = """
                {
                  "productId": %d,
                  "quantity": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, excessiveQty, sourceLocationId);

        mockMvc.perform(post("/api/inventory/dispatch")
                        .with(jwtAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isBadRequest());

        assertEquals(initialTotal, getTotalQuantityForProduct(testProductId));
    }

    @Test
    void transferStock_movesInventoryBetweenLocations() throws Exception {
        int initialSource = getQuantity(testProductId, sourceLocationId);
        int initialDest = getQuantity(testProductId, destLocationId);
        int initialTotal = initialSource + initialDest;
        int moveQty = 15;

        String body = """
                {
                  "productId": %d,
                  "quantity": %d,
                  "sourceLocationId": "%s",
                  "destinationLocationId": "%s"
                }
                """.formatted(testProductId, moveQty, sourceLocationId, destLocationId);

        mockMvc.perform(post("/api/inventory/transfer")
                        .with(jwtAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isOk());

        int afterSource = getQuantity(testProductId, sourceLocationId);
        int afterDest = getQuantity(testProductId, destLocationId);

        assertEquals(initialSource - moveQty, afterSource);
        assertEquals(initialDest + moveQty, afterDest);
        assertEquals(initialTotal, afterSource + afterDest);
    }

    @Test
    void transferStock_toOccupiedLocationWithDifferentProduct_returns409() throws Exception {
        String body = """
                {
                  "productId": %d,
                  "quantity": 5,
                  "sourceLocationId": "%s",
                  "destinationLocationId": "%s"
                }
                """.formatted(testProductId, sourceLocationId, occupiedLocationId);

        mockMvc.perform(post("/api/inventory/transfer")
                        .with(jwtAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isConflict());
    }

    @Test
    void receiveStock_withInvalidQuantity_returns400() throws Exception {
        int initialQty = getQuantity(testProductId, sourceLocationId);

        String body = """
                {
                  "productId": %d,
                  "quantity": 0,
                  "locationId": "%s"
                }
                """.formatted(testProductId, sourceLocationId);

        mockMvc.perform(post("/api/inventory/receive")
                        .with(jwtAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isBadRequest());

        assertEquals(initialQty, getQuantity(testProductId, sourceLocationId));
    }

    private static JwtRequestPostProcessor jwtAuth() {
        return jwt()
                .jwt(token -> token.subject(TEST_EMPLOYEE_EMAIL))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private int getQuantity(int productId, String locationId) {
        List<Integer> quantities = jdbcTemplate.query(
                """
                SELECT quantity
                FROM product_location
                WHERE product_id = ? AND locationid = ?
                """,
                (rs, rowNum) -> rs.getInt("quantity"),
                productId,
                locationId
        );
        return quantities.isEmpty() ? 0 : quantities.get(0);
    }

    private int getTotalQuantityForProduct(int productId) {
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(quantity), 0) FROM product_location WHERE product_id = ?",
                Integer.class,
                productId
        );
        return total != null ? total : 0;
    }

    private static int assertNotNullOrThrow(Integer value, String label) {
        assertNotNull(value, label + " should not be null");
        return value;
    }
}