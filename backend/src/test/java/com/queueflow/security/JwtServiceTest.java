package com.queueflow.security;

import com.queueflow.entity.Role;
import com.queueflow.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "TestSecretKeyThatIsDefinitelyLongEnoughForHmac256!";

    @Test
    void generatesAndValidatesTokenWithClaims() {
        JwtService jwtService = new JwtService(SECRET, 60);
        User user = new User();
        user.setId(42L);
        user.setFullName("Ananya Rao");
        user.setEmail("ananya@queueflow.test");
        user.setRole(Role.STAFF);

        String token = jwtService.generateToken(user);
        assertNotNull(token);
        assertTrue(jwtService.isValid(token));
        assertEquals("ananya@queueflow.test", jwtService.extractEmail(token));
        assertEquals("STAFF", jwtService.extractRole(token));
        assertNotNull(jwtService.extractExpiration(token));
    }

    @Test
    void rejectsShortSecret() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("too-short", 60));
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwtService = new JwtService(SECRET, 60);
        assertFalse(jwtService.isValid("invalid.token.value"));
    }
}
