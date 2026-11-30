package com.mpeda.app;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class BCryptTest {
    @Test
    void testBcrypt() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("1234");
        System.out.println("BCRYPT_HASH_1234: " + hash);
        org.junit.jupiter.api.Assertions.assertTrue(encoder.matches("1234", hash));
    }
}

