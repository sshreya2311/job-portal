package com.jobportal.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-bytes-long";

    @Test
    void generatedTokenReturnsSameEmail() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken("a@b.com", "CANDIDATE");
        assertEquals("a@b.com", service.extractEmail(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken("a@b.com", "CANDIDATE");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(JwtException.class, () -> service.extractEmail(tampered));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService service = new JwtService(SECRET, -1000);
        String token = service.generateToken("a@b.com", "CANDIDATE");
        assertThrows(JwtException.class, () -> service.extractEmail(token));
    }
}
