package com.ssms.security;

import com.ssms.entity.Role;
import com.ssms.entity.User;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private final JwtService jwtService = new JwtService(
            "test-secret-key-with-at-least-64-characters-for-hmac-sha256-signing-12345",
            60_000L, 120_000L
    );

    @Test
    void generatesAndValidatesJwtToken() {
        Role r = new Role();
        r.setName("STUDENT");
        User u = new User();
        u.setId(42L);
        u.setUsername("rohan");
        u.setEmail("rohan@sait.edu");
        u.setPasswordHash("hashed");
        u.setFirstName("Rohan");
        u.setLastName("Sharma");
        u.setStatus("ACTIVE");
        u.setRoles(Set.of(r));

        CustomUserDetails details = new CustomUserDetails(u);
        String token = jwtService.generateAccessToken(details);
        assertTrue(jwtService.isValid(token));
        assertEquals("rohan", jwtService.extractUsername(token));
        assertFalse(jwtService.isValid(token + "tampered"));
    }

    @Test
    void hashesOpaqueTokensDeterministically() {
        String raw = jwtService.generateOpaqueToken();
        assertEquals(64, jwtService.hashToken(raw).length());
        assertEquals(jwtService.hashToken(raw), jwtService.hashToken(raw));
        assertNotEquals(jwtService.hashToken(raw), jwtService.hashToken(raw + "x"));
    }
}
