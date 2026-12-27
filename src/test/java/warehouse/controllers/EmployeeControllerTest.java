package warehouse.controllers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import warehouse.model.Role;
import warehouse.model.TransactionType;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private int testEmployeeId;

    @BeforeEach
    void setUp() {
        cleanupTestData();

        Integer id = jdbcTemplate.queryForObject(
                """
                INSERT INTO employee (name, email, phone, address, role, password_hash)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING employeeid
                """,
                Integer.class,
                "Test Employee",
                "test.employee@example.com",
                "01160000000",
                "10 Test Street",
                Role.values()[0].name(),
                passwordEncoder.encode("test-password")
        );

        testEmployeeId = id;
    }

    @AfterEach
    void tearDown() {
        cleanupTestData();
    }

    private void cleanupTestData() {
        jdbcTemplate.update(
                """
                DELETE FROM "transaction"
                WHERE employeeid IN (SELECT employeeid FROM employee WHERE email LIKE 'test.%@example.com')
                """
        );
        jdbcTemplate.update("DELETE FROM product WHERE name = 'Test Tx Product'");
        jdbcTemplate.update("DELETE FROM supplier WHERE email = 'test.tx.supplier@example.com'");
        jdbcTemplate.update("DELETE FROM employee WHERE email LIKE 'test.%@example.com'");
    }

    @Test
    void getAllEmployees_returnsJsonArray() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(testEmployeeId)))
                .andExpect(jsonPath("$[?(@.id == %d)].name", testEmployeeId).value("Test Employee"));
    }

    @Test
    void getEmployeeById_returnsExpectedEmployee() throws Exception {
        mockMvc.perform(get("/api/employees/{id}", testEmployeeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testEmployeeId))
                .andExpect(jsonPath("$.name").value("Test Employee"))
                .andExpect(jsonPath("$.email").value("test.employee@example.com"))
                .andExpect(jsonPath("$.phone").value("01160000000"))
                .andExpect(jsonPath("$.address").value("10 Test Street"))
                .andExpect(jsonPath("$.role").value(Role.values()[0].name()));
    }

    @Test
    void getEmployeeById_whenNotFound_returns404() throws Exception {
        int missingId = missingEmployeeId();

        mockMvc.perform(get("/api/employees/{id}", missingId))
                .andExpect(status().isNotFound());
    }

    @Test
    void createEmployee_returnsCreatedEmployee() throws Exception {
        String roleName = Role.values()[0].name();
        String body = """
        {
          "name": "Test Created Employee",
          "email": "test.created@example.com",
          "phone": "01161112222",
          "address": "22 Warehouse Way",
          "role": "%s",
          "password": "test-password"
        }
        """.formatted(roleName);

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Test Created Employee"))
                .andExpect(jsonPath("$.email").value("test.created@example.com"))
                .andExpect(jsonPath("$.phone").value("01161112222"))
                .andExpect(jsonPath("$.address").value("22 Warehouse Way"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.role").value(roleName));
    }

    @Test
    void createEmployee_withInvalidData_returns400() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "phone": "",
                  "address": "",
                  "role": null
                }
                """;

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateEmployee_returnsUpdatedEmployee() throws Exception {
        String roleName = Role.values()[0].name();
        String body = """
                {
                  "name": "Test Employee Updated",
                  "email": "test.updated@example.com",
                  "phone": "01169998888",
                  "address": "99 Updated Lane",
                  "role": "%s"
                }
                """.formatted(roleName);

        mockMvc.perform(put("/api/employees/{id}", testEmployeeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testEmployeeId))
                .andExpect(jsonPath("$.name").value("Test Employee Updated"))
                .andExpect(jsonPath("$.email").value("test.updated@example.com"))
                .andExpect(jsonPath("$.phone").value("01169998888"))
                .andExpect(jsonPath("$.address").value("99 Updated Lane"))
                .andExpect(jsonPath("$.role").value(roleName));
    }

    @Test
    void deleteEmployee_withoutTransactions_returns204() throws Exception {
        mockMvc.perform(delete("/api/employees/{id}", testEmployeeId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employees/{id}", testEmployeeId))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteEmployee_withTransactions_returns409() throws Exception {
        Integer supplierId = jdbcTemplate.queryForObject(
                """
                INSERT INTO supplier (name, phone, email, address)
                VALUES (?, ?, ?, ?)
                RETURNING supplierid
                """,
                Integer.class,
                "Test Tx Supplier",
                "01160001111",
                "test.tx.supplier@example.com",
                "1 Tx Road"
        );

        Integer productId = jdbcTemplate.queryForObject(
                """
                INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING productid
                """,
                Integer.class,
                "Test Tx Product",
                "Blocks employee delete",
                5.00,
                10.00,
                2,
                supplierId
        );

        jdbcTemplate.update(
                """
                INSERT INTO "transaction" (productid, employeeid, type, quantity, date, time)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                productId,
                testEmployeeId,
                TransactionType.IN.name(),
                10,
                LocalDate.now(),
                LocalTime.now()
        );

        mockMvc.perform(delete("/api/employees/{id}", testEmployeeId))
                .andExpect(status().isConflict());
    }

    private int missingEmployeeId() {
        Integer id = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(employeeid), 0) + 99999 FROM employee",
                Integer.class
        );
        return id != null ? id : 99999;
    }
}