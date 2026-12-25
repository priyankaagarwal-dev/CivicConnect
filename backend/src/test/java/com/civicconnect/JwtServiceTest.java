package com.civicconnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.civicconnect.config.JwtProperties;
import com.civicconnect.entity.Role;
import com.civicconnect.entity.User;
import com.civicconnect.security.JwtService;
import com.civicconnect.security.UserPrincipal;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static String randomKey(int bytes) {
        byte[] buf = new byte[bytes];
        new SecureRandom().nextBytes(buf);
        return Base64.getEncoder().encodeToString(buf);
    }

    @Test
    void generatesAndValidatesToken() {
        JwtService service = new JwtService(new JwtProperties(randomKey(32), 60_000));
        User user = new User("Asha Rao", "asha@example.com", "hashed", Role.ROLE_CITIZEN, null);
        ReflectionTestUtils.setField(user, "id", 42L);
        UserPrincipal principal = new UserPrincipal(user);

        String token = service.generateToken(principal);

        assertThat(service.isTokenValid(token)).isTrue();
        assertThat(service.extractUserId(token)).isEqualTo(42L);
        assertThat(service.extractRole(token)).isEqualTo("ROLE_CITIZEN");
    }

    @Test
    void rejectsTamperedOrForeignSignedToken() {
        JwtService issuer = new JwtService(new JwtProperties(randomKey(32), 60_000));
        JwtService verifier = new JwtService(new JwtProperties(randomKey(32), 60_000));
        User user = new User("Ravi", "ravi@example.com", "hashed", Role.ROLE_ADMIN, null);
        ReflectionTestUtils.setField(user, "id", 7L);

        String token = issuer.generateToken(new UserPrincipal(user));
        assertThat(verifier.isTokenValid(token)).isFalse();
        assertThat(issuer.isTokenValid(token + "tampered")).isFalse();
    }

    @Test
    void rejectsShortSecret() {
        String shortKey = randomKey(16);
        assertThatThrownBy(() -> new JwtService(new JwtProperties(shortKey, 60_000)))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("32 bytes");
    }
}
