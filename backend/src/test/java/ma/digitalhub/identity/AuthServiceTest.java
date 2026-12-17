package ma.digitalhub.identity;

import ma.digitalhub.identity.dto.AuthResponse;
import ma.digitalhub.identity.dto.LoginRequest;
import ma.digitalhub.identity.dto.RegisterRequest;
import ma.digitalhub.identity.repo.RoleRepository;
import ma.digitalhub.identity.repo.UserRepository;
import ma.digitalhub.shared.config.SecurityProperties;
import ma.digitalhub.shared.error.BusinessException;
import ma.digitalhub.shared.error.ConflictException;
import ma.digitalhub.shared.security.AppPrincipal;
import ma.digitalhub.shared.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository users;
    @Mock private RoleRepository roles;
    @Mock private RefreshTokenService refreshTokens;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;

    private AuthService authService;
    private SecurityProperties securityProperties;

    private final RegisterRequest registerRequest = new RegisterRequest(
            "Buyer@DigitalHub.ma", "strong-pass-1", "Buyer One", null);

    @BeforeEach
    void setUp() {
        securityProperties = new SecurityProperties(
                "http://localhost:4200", 10, 300, 5, 3600, 5, 15);
        authService = new AuthService(users, roles, refreshTokens, passwordEncoder,
                authenticationManager, jwtService, securityProperties);
    }

    private User activeUser() {
        User user = new User();
        user.setEmail("buyer@digitalhub.ma");
        user.setPasswordHash("$2a$12$hash");
        user.setFullName("Buyer One");
        user.setStatus(UserStatus.ACTIVE);
        user.getRoles().add(new Role((short) 10, RoleName.CUSTOMER, "Buyer"));
        return user;
    }

    // ---------- register ----------

    @Test
    @DisplayName("register: taken email -> EMAIL_TAKEN conflict")
    void registerDuplicateEmail() {
        when(users.existsByEmailIgnoreCase(registerRequest.email())).thenReturn(true);
        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("register: success issues access + refresh tokens")
    void registerSuccess() {
        when(users.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(roles.findByName(RoleName.CUSTOMER))
                .thenReturn(Optional.of(new Role((short) 10, RoleName.CUSTOMER, "Buyer")));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(java.util.UUID.randomUUID());
            return u;
        });
        when(jwtService.generateAccessToken(any(AppPrincipal.class))).thenReturn("access-token");
        when(jwtService.accessTokenTtlMinutes()).thenReturn(15);
        var issue = new RefreshTokenService.RefreshTokenIssue(
                "refresh-token", new RefreshToken());
        when(refreshTokens.issue(any(User.class))).thenReturn(issue);

        AuthResponse response = authService.register(registerRequest);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.user().roles()).containsExactly("CUSTOMER");
    }

    // ---------- login ----------

    @Test
    @DisplayName("login: unknown email -> identical INVALID_CREDENTIALS as wrong password")
    void loginUnknownEmail() {
        when(users.findByEmailIgnoreCase("buyer@digitalhub.ma")).thenReturn(Optional.empty());
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("buyer@digitalhub.ma", "whatever-1")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email or password is incorrect");
    }

    @Test
    @DisplayName("login: wrong password increments failures, never reveals which part failed")
    void loginWrongPasswordCounts() {
        User user = activeUser();
        when(users.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(new LoginRequest(user.getEmail(), "wrong-pass-1")))
                .isInstanceOf(BusinessException.class);
        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
        verify(users).save(user);
    }

    @Test
    @DisplayName("login: 5th failure locks the account")
    void loginLockout() {
        User user = activeUser();
        user.setFailedLoginAttempts(4);
        when(users.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(new LoginRequest(user.getEmail(), "wrong-pass-1")))
                .isInstanceOf(BusinessException.class);
        assertThat(user.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(user.getLockedUntil()).isAfter(OffsetDateTime.now(ZoneOffset.UTC));
    }

    @Test
    @DisplayName("login: locked account returns ACCOUNT_LOCKED before password check")
    void loginLockedAccount() {
        User user = activeUser();
        user.setLockedUntil(OffsetDateTime.now(ZoneOffset.UTC).plus(10, ChronoUnit.MINUTES));
        when(users.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest(user.getEmail(), "any-pass-123")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Too many failed attempts");
        verify(authenticationManager, never()).authenticate(any());
    }

    // ---------- refresh ----------

    @Test
    @DisplayName("refresh: reusing a revoked token revokes the whole family")
    void refreshReuseDetection() {
        User user = activeUser();
        user.setId(java.util.UUID.randomUUID());
        RefreshToken token = new RefreshToken();
        token.setId(java.util.UUID.randomUUID());
        token.setUser(user);
        token.setRevoked(true);
        when(refreshTokens.findByRawToken("reused-token")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.refresh("reused-token"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Refresh token is invalid");
        verify(refreshTokens).revokeAllForUser(user.getId());
    }
}
