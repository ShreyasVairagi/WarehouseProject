package warehouse.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class PasswordHashGenTest {

    @Test
    void printHash() {
        var encoder = new BCryptPasswordEncoder();
        System.out.println(encoder.encode("test-password"));
    }
}