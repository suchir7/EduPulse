package com.edupulse.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil("edupulse-super-secret-key-change-me-in-prod-32bytes", 60_000);

    @Test
    void generatesTokenThatIsValid() {
        String token = jwtUtil.generateToken("faculty1", List.of("FACULTY"));
        assertTrue(jwtUtil.isValid(token));
    }

    @Test
    void extractsUsernameAndRoles() {
        String token = jwtUtil.generateToken("admin", List.of("ADMIN", "FACULTY"));
        assertEquals("admin", jwtUtil.extractUsername(token));
        assertEquals(List.of("ADMIN", "FACULTY"), jwtUtil.extractRoles(token));
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtUtil.generateToken("student1", List.of("STUDENT"));
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertFalse(jwtUtil.isValid(tampered));
    }

    @Test
    void rejectsExpiredToken() throws InterruptedException {
        JwtUtil shortLived = new JwtUtil("edupulse-super-secret-key-change-me-in-prod-32bytes", 1);
        String token = shortLived.generateToken("student1", List.of("STUDENT"));
        Thread.sleep(15);
        assertFalse(shortLived.isValid(token));
    }
}
