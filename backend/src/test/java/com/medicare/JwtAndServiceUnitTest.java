package com.medicare;

import com.medicare.entity.Role;
import com.medicare.entity.RoleName;
import com.medicare.entity.User;
import com.medicare.security.JwtService;
import com.medicare.security.UserPrincipal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAndServiceUnitTest {

    @Test
    void jwtServiceGeneratesAndValidatesToken() {
        JwtService jwtService = new JwtService(
                "UnitTestSecretKeyForMediCareHmsJwtSigning256BitsMinimumLength2026!", 3600000);
        User user = new User();
        user.setId(42L);
        user.setUsername("dr.test");
        user.setEmail("dr.test@medicare.example");
        user.setFullName("Dr. Test");
        user.setPasswordHash("hashed");
        user.setRole(new Role(RoleName.DOCTOR, "Doctor"));
        user.setActive(true);

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);

        assertThat(jwtService.extractUsername(token)).isEqualTo("dr.test");
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();

        user.setActive(false);
        assertThat(jwtService.isTokenValid(token, new UserPrincipal(user))).isFalse();
    }
}
