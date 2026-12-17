package ma.digitalhub.shared.security;

import ma.digitalhub.shared.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef"; // 32 bytes

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, 15, 30, "digitalhub"));
    }

    @Test
    @DisplayName("roundtrip: roles and email survive generate -> parse")
    void roundtrip() {
        AppPrincipal principal = new AppPrincipal(
                UUID.randomUUID(), "seller@digitalhub.ma",
                new LinkedHashSet<>(Set.of("SELLER", "CUSTOMER")));
        String token = jwtService.generateAccessToken(principal);

        AppPrincipal parsed = jwtService.parseAccessToken(token);

        assertThat(parsed).isNotNull();
        assertThat(parsed.userId()).isEqualTo(principal.userId());
        assertThat(parsed.email()).isEqualTo("seller@digitalhub.ma");
        assertThat(parsed.roles()).containsExactlyInAnyOrder("SELLER", "CUSTOMER");
    }

    @Test
    @DisplayName("tampered or malformed tokens are rejected (null principal)")
    void tamperedTokenRejected() {
        String token = jwtService.generateAccessToken(
                new AppPrincipal(UUID.randomUUID(), "a@b.co", Set.of("CUSTOMER")));
        assertThat(jwtService.parseAccessToken(token + "x")).isNull();
        assertThat(jwtService.parseAccessToken("not-a-jwt")).isNull();
        assertThat(jwtService.parseAccessToken("")).isNull();
    }

    @Test
    @DisplayName("missing or short secret refuses to boot")
    void shortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtProperties("short", 15, 30, "digitalhub"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtProperties("   ", 15, 30, "digitalhub"))
                .isInstanceOf(IllegalStateException.class);
    }
}
