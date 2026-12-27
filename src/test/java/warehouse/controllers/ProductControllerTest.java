package warehouse.controllers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private int testSupplierId;
    private int testProductId;
    private int missingSupplierId;

    @BeforeEach
    void setUp() {
        Integer supplierId = jdbcTemplate.queryForObject(
                """
                INSERT INTO supplier (name, phone, email, address)
                VALUES (?, ?, ?, ?)
                RETURNING supplierid
                """,
                Integer.class,
                "Test Supplier",
                "0116 000 0000",
                "test-supplier@example.com",
                "1 Test Lane"
        );
        this.testSupplierId = Objects.requireNonNull(supplierId);

        Integer productId = jdbcTemplate.queryForObject(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING productid
                """,
                Integer.class,
                "Test Product",
                "Seeded fixture product",
                10.00,
                20.00,
                5,
                this.testSupplierId
        );
        this.testProductId = Objects.requireNonNull(productId);

        Integer missingSupplierId = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(supplierid), 0) + 99999 FROM supplier",
                Integer.class
        );
        this.missingSupplierId = Objects.requireNonNull(missingSupplierId);
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.update(
                """
                DELETE FROM "transaction"
                WHERE productid = ?
                   OR productid IN (SELECT productid FROM product WHERE supplierid = ?)
                """,
                testProductId,
                testSupplierId
        );
        jdbcTemplate.update(
                """
                DELETE FROM product_location
                WHERE product_id = ?
                   OR product_id IN (SELECT productid FROM product WHERE supplierid = ?)
                """,
                testProductId,
                testSupplierId
        );
        jdbcTemplate.update(
                "DELETE FROM product WHERE productid = ? OR supplierid = ?",
                testProductId,
                testSupplierId
        );
        jdbcTemplate.update(
                "DELETE FROM supplier WHERE supplierid = ?",
                testSupplierId
        );
    }


    @Test
    void getAllProducts_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getAllProducts_returnsProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").value("Test Product"));
    }

    @Test
    void getAllProducts_whenNoProducts_returnsEmptyArray() throws Exception {
        jdbcTemplate.update("DELETE FROM \"transaction\"");
        jdbcTemplate.update("DELETE FROM product_location");
        jdbcTemplate.update("DELETE FROM product");

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                 .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getProductById_returnsExpectedProduct() throws Exception {
        int knownProductId = testProductId;
        String expectedName = "Test Product";

        mockMvc.perform(get("/api/products/{id}", knownProductId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(knownProductId))
                .andExpect(jsonPath("$.name").value(expectedName));
    }

    @Test
    void getProductById_whenProductDoesNotExist_returns404() throws Exception{
        int fakeID = 999999999;
        String expectedName = "Fake Name";

        mockMvc.perform(get("/api/products/{id}",fakeID ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());

    }

    @Test
    void getProductById_returnsSupplierDetails() throws Exception {
        String expectedSupplierName = "Test Supplier";

        mockMvc.perform(get("/api/products/{id}", testProductId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(testProductId))
                .andExpect(jsonPath("$.supplierId").value(testSupplierId))
                .andExpect(jsonPath("$.supplierName").value(expectedSupplierName));
    }

    @Test
    void createProduct_returnsCreatedProduct() throws Exception {
        int knownSupplierId = testSupplierId;

        String requestBody = """
                {
                  "name": "Test Widget",
                  "description": "Created in MockMvc test",
                  "buyPrice": 12.50,
                  "sellPrice": 24.99,
                  "minimumStock": 10,
                  "supplierId": %d
                }
                """.formatted(knownSupplierId);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Test Widget"))
                .andExpect(jsonPath("$.description").value("Created in MockMvc test"))
                .andExpect(jsonPath("$.buyPrice").value(12.50))
                .andExpect(jsonPath("$.sellPrice").value(24.99))
                .andExpect(jsonPath("$.minimumStock").value(10))
                .andExpect(jsonPath("$.supplierId").value(knownSupplierId))
                .andExpect(header().exists(HttpHeaders.LOCATION));
    }

    @Test
    void createProduct_savesProductToDatabase() throws Exception {
        int knownSupplierId = testSupplierId;

        String requestBody = """
            {
              "name": "Test Chocolate",
              "description": "Created in MockMvc test",
              "buyPrice": 1.50,
              "sellPrice": 2.50,
              "minimumStock": 10,
              "supplierId": %d
            }
            """.formatted(knownSupplierId);

        MvcResult result = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        int productId = response.get("id").asInt();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM product WHERE productid = ?",
                Integer.class,
                productId
        );

        assertEquals(1, count);
    }

    @Test
    void createProduct_withBlankName_returns400AndErrorMessage() throws Exception {
        String requestBody = """
                {
                  "name": "   ",
                  "description": "Blank name test",
                  "buyPrice": 12.50,
                  "sellPrice": 24.99,
                  "minimumStock": 10,
                  "supplierId": 1
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void createProduct_withInvalidSupplierId_returns400AndErrorMessage() throws Exception {
        String requestBody = """
                {
                  "name": "Test Widget",
                  "description": "Invalid supplier ID test",
                  "buyPrice": 12.50,
                  "sellPrice": 24.99,
                  "minimumStock": 10,
                  "supplierId": 0
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void createProduct_withNonexistentSupplier_returns404AndErrorMessage() throws Exception {
        String requestBody = """
                {
                  "name": "Test Widget",
                  "description": "Nonexistent supplier test",
                  "buyPrice": 12.50,
                  "sellPrice": 24.99,
                  "minimumStock": 10,
                  "supplierId": 999999
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("999999")));
    }

    @Test
    void updateProduct_returnsUpdatedProduct() throws Exception {
        int existingProductId = testProductId;
        int supplierId = testSupplierId;

        String requestBody = """
                {
                  "name": "Updated Widget",
                  "description": "Updated via PUT",
                  "buyPrice": 15.00,
                  "sellPrice": 29.99,
                  "minimumStock": 20,
                  "supplierId": %d
                }
                """.formatted(supplierId);

        mockMvc.perform(put("/api/products/{id}", existingProductId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(existingProductId))
                .andExpect(jsonPath("$.name").value("Updated Widget"))
                .andExpect(jsonPath("$.description").value("Updated via PUT"))
                .andExpect(jsonPath("$.buyPrice").value(15.00))
                .andExpect(jsonPath("$.sellPrice").value(29.99))
                .andExpect(jsonPath("$.minimumStock").value(20))
                .andExpect(jsonPath("$.supplierId").value(supplierId));
    }

    @Test
    void updateProduct_updatesDatabase() throws Exception {
        int existingProductId = testProductId;
        int supplierId = testSupplierId;

        String requestBody = """
                {
                  "name": "Persisted Widget",
                  "description": "Verified via follow-up GET",
                  "buyPrice": 18.25,
                  "sellPrice": 34.50,
                  "minimumStock": 15,
                  "supplierId": %d
                }
                """.formatted(supplierId);

        mockMvc.perform(put("/api/products/{id}", existingProductId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/products/{id}", existingProductId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Persisted Widget"))
                .andExpect(jsonPath("$.description").value("Verified via follow-up GET"))
                .andExpect(jsonPath("$.buyPrice").value(18.25))
                .andExpect(jsonPath("$.sellPrice").value(34.50))
                .andExpect(jsonPath("$.minimumStock").value(15));
    }

    @Test
    void updateProduct_whenNotFound_returns404() throws Exception {
        int missingProductId = 999999;

        String requestBody = """
                {
                  "name": "Ghost Widget",
                  "description": "Missing product",
                  "buyPrice": 10.00,
                  "sellPrice": 20.00,
                  "minimumStock": 5,
                  "supplierId": 1
                }
                """;

        mockMvc.perform(put("/api/products/{id}", missingProductId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateProduct_withInvalidRequest_returns400() throws Exception {
        int existingProductId = testProductId;

        String requestBody = """
                {
                  "name": "",
                  "description": "Invalid payload",
                  "buyPrice": -1.00,
                  "sellPrice": 0,
                  "minimumStock": 0,
                  "supplierId": 0
                }
                """;

        mockMvc.perform(put("/api/products/{id}", existingProductId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateProduct_withNonexistentSupplier_returns404() throws Exception {
        int nonexistentSupplierId = testSupplierId;

        String requestBody = """
                {
                  "name": "Test Product2",
                  "description": "Missing supplier",
                  "buyPrice": 15.00,
                  "sellPrice": 29.99,
                  "minimumStock": 20,
                  "supplierId": %d
                }
                """.formatted(nonexistentSupplierId);

        mockMvc.perform(put("/api/products/{id}", missingSupplierId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteProduct_returns204() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", testProductId))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteProduct_removesProductFromDatabase() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", testProductId))
                .andExpect(status().isNoContent());

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM product WHERE productid = ?",
                Integer.class,
                testProductId
        );

        assertEquals(0, count);
    }

    @Test
    void deleteProduct_whenNotFound_returns404() throws Exception {
        int missingProductId = testProductId + 99999;

        mockMvc.perform(delete("/api/products/{id}", missingProductId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteProduct_withNonZeroStock_returns409() throws Exception {
        String locationId = jdbcTemplate.queryForObject(
                "SELECT locationid FROM storage_location LIMIT 1",
                String.class
        );

        jdbcTemplate.update(
                """
                INSERT INTO product_location (product_id, locationid, quantity)
                VALUES (?, ?, ?)
                """,
                testProductId,
                locationId,
                10
        );

        mockMvc.perform(delete("/api/products/{id}", testProductId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM product WHERE productid = ?",
                Integer.class,
                testProductId
        );

        assertEquals(1, count);
    }
}