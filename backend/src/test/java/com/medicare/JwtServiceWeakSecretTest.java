package com.medicare;

import com.medicare.entity.Role;
import com.medicare.entity.RoleName;
import com.medicare.entity.User;
import com.medicare.security.JwtService;
import com.medicare.security.UserPrincipal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceWeakSecretTest {

    private static final String SECRET = "UnitTestSecretKeyForMediCareHmsJwtSigning256BitsMinimumLength2026!";

    private UserPrincipal buildPrincipal() {
        User user = new User();
        user.setId(99L);
        user.setUsername("nurse.maya");
        user.setEmail("nurse.maya@medicare.example");
        user.setFullName("Nurse Maya");
        user.setPasswordHash("hashed");
        user.setRole(new Role(RoleName.NURSE, "Nurse"));
        user.setActive(true);
        return new UserPrincipal(user);
    }

    @Test
    void rejectsBlankSecretAndNonPositiveExpiration() {
        assertThatThrownBy(() -> new JwtService("   ", 3600000))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JwtService(SECRET, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsSecretsShorterThanTheHs256MinimumKeyLength() {
        assertThatThrownBy(() -> new JwtService("short-secret", 3600000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 256 bits");
    }

    @Test
    void extractsRoleAndUserIdAndReturnsFalseForTamperedTokens() {
        JwtService jwtService = new JwtService(SECRET, 3600000);
        UserPrincipal principal = buildPrincipal();
        String token = jwtService.generateToken(principal);

        assertThat(jwtService.extractRole(token)).isEqualTo("NURSE");
        assertThat(jwtService.extractUserId(token)).isEqualTo(99L);
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
        assertThat(jwtService.isTokenValid(token + "tamper", principal)).isFalse();
        assertThat(jwtService.isTokenValid(" ", principal)).isFalse();
    }
}
