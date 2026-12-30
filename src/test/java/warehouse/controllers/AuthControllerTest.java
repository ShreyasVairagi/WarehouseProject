package warehouse.controllers;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import warehouse.model.Role;


import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.not;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    private static final String ADMIN_EMAIL = "jwt.admin@example.com";
    private static final String ADMIN_PASSWORD = "admin-password";
    private static final String MANAGER_EMAIL = "jwt.manager@example.com";
    private static final String MANAGER_PASSWORD = "manager-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void setUp() {
        cleanupTestEmployees();

        insertEmployee("JWT Admin", ADMIN_EMAIL, "01160000101", "1 Admin Lane", Role.ADMIN, ADMIN_PASSWORD);
        insertEmployee("JWT Manager", MANAGER_EMAIL, "01160000102", "2 Manager Lane", Role.MANAGER, MANAGER_PASSWORD);
    }

    @AfterEach
    void tearDown() {
        cleanupTestEmployees();
    }

    private void insertEmployee(
            String name,
            String email,
            String phone,
            String address,
            Role role,
            String rawPassword
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO employee (name, email, phone, address, role, password_hash)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                name,
                email,
                phone,
                address,
                role.name(),
                passwordEncoder.encode(rawPassword)
        );
    }

    private void cleanupTestEmployees() {
        jdbcTemplate.update(
                """
                DELETE FROM "transaction"
                WHERE employeeid IN (SELECT employeeid FROM employee WHERE email LIKE 'jwt.%@example.com')
                """
        );
        jdbcTemplate.update("DELETE FROM employee WHERE email LIKE 'jwt.%@example.com'");
    }

    @Test
    void login_withValidAdminCredentials_returns200AndToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not(emptyOrNullString())));
    }

    @Test
    void login_withInvalidPassword_returns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(ADMIN_EMAIL, "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProducts_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProducts_withValidAdminJwt_returns200() throws Exception {
        String token = loginAndGetToken(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void getEmployees_withManagerJwt_returns403() throws Exception {
        String token = loginAndGetToken(MANAGER_EMAIL, MANAGER_PASSWORD);

        mockMvc.perform(get("/api/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void getProducts_withExpiredJwt_returns401() throws Exception {
        String expiredToken = createExpiredToken(ADMIN_EMAIL, Role.ADMIN.name());

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private String createExpiredToken(String subject, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(now.minus(2, ChronoUnit.HOURS))
                .expiresAt(now.minus(1, ChronoUnit.HOURS))
                .claim("role", role)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String loginJson(String email, String password) {
        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }
}