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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class SupplierControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int testSupplierId;
    private int createdSupplierId;

    @BeforeEach
    void setUp() {
        cleanupTestData();

        Integer id = jdbcTemplate.queryForObject(
                """
                INSERT INTO supplier (name, phone, email, address)
                VALUES (?, ?, ?, ?)
                RETURNING supplierid
                """,
                Integer.class,
                "Test Supplier",
                "01160000000",
                "test.supplier@example.com",
                "10 Test Street"
        );
        testSupplierId = id;
    }

    @AfterEach
    void tearDown() {
        cleanupTestData();
    }

    private void cleanupTestData() {
        jdbcTemplate.update(
                """
                DELETE FROM "transaction"
                WHERE productid IN (
                    SELECT productid FROM product
                    WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email LIKE 'test.%@example.com')
                )
                """
        );
        jdbcTemplate.update(
                """
                DELETE FROM product
                WHERE supplierid IN (SELECT supplierid FROM supplier WHERE email LIKE 'test.%@example.com')
                """
        );
        jdbcTemplate.update("DELETE FROM supplier WHERE email LIKE 'test.%@example.com'");
    }

    @Test
    void getAllSuppliers_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/suppliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(testSupplierId)))
                .andExpect(jsonPath("$[?(@.id == %d)].name", testSupplierId).value("Test Supplier"));
    }

    @Test
    void getSupplierById_returnsExpectedSupplier() throws Exception {
        mockMvc.perform(get("/api/suppliers/{id}", testSupplierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testSupplierId))
                .andExpect(jsonPath("$.name").value("Test Supplier"))
                .andExpect(jsonPath("$.phone").value("01160000000"))
                .andExpect(jsonPath("$.email").value("test.supplier@example.com"));
    }

    @Test
    void getSupplierById_whenNotFound_returns404() throws Exception {
        int missingId = missingSupplierId();

        mockMvc.perform(get("/api/suppliers/{id}", missingId))
                .andExpect(status().isNotFound());
    }

    @Test
    void createSupplier_returnsCreatedSupplier() throws Exception {
        String body = """
                {
                  "name": "Test Created Supplier",
                  "email": "test.created@example.com",
                  "phone": "01161112222",
                  "address": "22 Warehouse Way"
                }
                """;

        String location = mockMvc.perform(post("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Test Created Supplier"))
                .andExpect(jsonPath("$.email").value("test.created@example.com"))
                .andReturn()
                .getResponse()
                .getHeader("Location");

        if (location != null) {
            createdSupplierId = Integer.parseInt(location.substring(location.lastIndexOf('/') + 1));
        }
    }

    @Test
    void createSupplier_withInvalidData_returns400() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "phone": "01160000000",
                  "address": "10 Test Street"
                }
                """;

        mockMvc.perform(post("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateSupplier_returnsUpdatedSupplier() throws Exception {
        String body = """
                {
                  "name": "Test Supplier Updated",
                  "email": "test.updated@example.com",
                  "phone": "01169998888",
                  "address": "99 Updated Lane"
                }
                """;

        mockMvc.perform(put("/api/suppliers/{id}", testSupplierId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testSupplierId))
                .andExpect(jsonPath("$.name").value("Test Supplier Updated"))
                .andExpect(jsonPath("$.email").value("test.updated@example.com"));
    }

    @Test
    void deleteSupplier_withoutProducts_returns204() throws Exception {
        mockMvc.perform(delete("/api/suppliers/{id}", testSupplierId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/suppliers/{id}", testSupplierId))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteSupplier_withAssociatedProducts_returns409() throws Exception {
        jdbcTemplate.update(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                "Test Linked Product",
                "Blocks supplier delete",
                10.00,
                20.00,
                5,
                testSupplierId
        );

        mockMvc.perform(delete("/api/suppliers/{id}", testSupplierId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("supplier")));
    }

    private int missingSupplierId() {
        Integer id = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(supplierid), 0) + 99999 FROM supplier",
                Integer.class
        );
        return id != null ? id : 99999;
    }
}