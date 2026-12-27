package warehouse.controllers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import warehouse.model.Role;

import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class InventoryStockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String sourceLocationId;
    private String destLocationId;
    private int testSupplierId;
    private int testEmployeeId;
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
                ORDER BY (sl.capacity - COALESCE(pl.used_qty, 0)) DESC, sl.locationid
                LIMIT 2
                """,
                String.class
        );

        if (locationIds.size() < 2) {
            throw new IllegalStateException("Need at least 2 existing rows in storage_location.");
        }
        sourceLocationId = locationIds.get(0);
        destLocationId = locationIds.get(1);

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
                Role.values()[0].name(),
                "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
        );
        testEmployeeId = assertNotNullOrThrow(empId, "employeeid");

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

        // Keep initial qty low enough (40) that receive (+15), dispatch (-10), and transfer (-15) stay <= 100.
        jdbcTemplate.update(
                """
                INSERT INTO product_location (product_id, locationid, quantity)
                VALUES (?, ?, ?), (?, ?, ?)
                """,
                testProductId, sourceLocationId, 40,
                lowStockProductId, sourceLocationId, 2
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
                WHERE employeeid IN (SELECT employeeid FROM employee WHERE email = 'test.inv.employee@example.com')
                   OR productid IN (
                       SELECT productid FROM product
                       WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email = 'test.inv.supplier@example.com')
                   )
                """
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
                "DELETE FROM employee WHERE email = 'test.tx.emp1@example.com'"
        );
        jdbcTemplate.update("DELETE FROM supplier WHERE email = 'test.inv.supplier@example.com'");
    }

    @Test
    void getAllInventory_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/inventory/"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].productId", hasItem(testProductId)));
    }

    @Test
    void getInventoryByProduct_returnsExpectedStock() throws Exception {
        mockMvc.perform(get("/api/inventory/product/{id}", testProductId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(testProductId))
                .andExpect(jsonPath("$[0].locationId").value(sourceLocationId))
                .andExpect(jsonPath("$[0].quantity").value(40));
    }

    @Test
    void getLowStock_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/inventory/low-stock"))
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
                  "employeeId": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, addQty, testEmployeeId, sourceLocationId);

        mockMvc.perform(post("/api/inventory/receive")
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
                  "employeeId": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, dispatchQty, testEmployeeId, sourceLocationId);

        mockMvc.perform(post("/api/inventory/dispatch")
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
                  "employeeId": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, excessiveQty, testEmployeeId, sourceLocationId);

        mockMvc.perform(post("/api/inventory/dispatch")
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
                  "employeeId": %d,
                  "sourceLocationId": "%s",
                  "destinationLocationId": "%s"
                }
                """.formatted(testProductId, moveQty, testEmployeeId, sourceLocationId, destLocationId);

        mockMvc.perform(post("/api/inventory/transfer")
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
    void receiveStock_withInvalidQuantity_returns400() throws Exception {
        int initialQty = getQuantity(testProductId, sourceLocationId);

        String body = """
                {
                  "productId": %d,
                  "quantity": 0,
                  "employeeId": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, testEmployeeId, sourceLocationId);

        mockMvc.perform(post("/api/inventory/receive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isBadRequest());

        assertEquals(initialQty, getQuantity(testProductId, sourceLocationId));
    }

    @Test
    void receiveStock_exceedingCapacity_returns400() throws Exception {
        int initialQty = getQuantity(testProductId, sourceLocationId);

        // Fill sourceLocationId up to its DB capacity so adding more triggers StockCapacityException.
        Integer capObj = jdbcTemplate.queryForObject(
                "SELECT capacity FROM storage_location WHERE locationid = ?",
                Integer.class,
                sourceLocationId
        );
        Integer usedObj = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(quantity), 0) FROM product_location WHERE locationid = ?",
                Integer.class,
                sourceLocationId
        );
        int capacity = capObj != null ? capObj : 100;
        int used = usedObj != null ? usedObj : 0;

        int fillerQty = Math.max(0, capacity - used);
        if (fillerQty > 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO product_location (product_id, locationid, quantity)
                    VALUES (?, ?, ?)
                    ON CONFLICT (product_id, locationid)
                    DO UPDATE SET quantity = product_location.quantity + EXCLUDED.quantity
                    """,
                    lowStockProductId, sourceLocationId, fillerQty
            );
        }

        // Send a quantity that fits the planner's `100 - dbQuantity` check if needed,
        // or exceeds capacity once spilled to the same full bin.
        int overflowQty = Math.max(1, (100 - initialQty) + 10);

        String body = """
                {
                  "productId": %d,
                  "quantity": %d,
                  "employeeId": %d,
                  "locationId": "%s"
                }
                """.formatted(testProductId, overflowQty, testEmployeeId, sourceLocationId);

        mockMvc.perform(post("/api/inventory/receive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isConflict());

        assertEquals(initialQty, getQuantity(testProductId, sourceLocationId));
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