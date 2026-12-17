package ma.digitalhub.identity;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * Registration, login with brute-force lockout, and refresh rotation.
 * Login failures never reveal whether the email exists.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenService refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SecurityProperties securityProperties;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("EMAIL_TAKEN", "An account already exists for this email");
        }
        User user = new User();
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setStatus(UserStatus.ACTIVE);
        roleRepository.findByName(RoleName.CUSTOMER)
                .ifPresent(role -> user.getRoles().add(role));
        User saved = userRepository.save(user);
        return issueTokensFor(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElse(null);
        if (user == null) {
            // burn comparable time to avoid a user-enumeration oracle
            passwordEncoder.matches(request.password(),
                    "$2a$12$C6UzMDM.H6dfI/f/IKcEeO1Y6d3C8w2mZk0bXj2eF0qZm9Qx1y2cO");
            throw invalidCredentials();
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new BusinessException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                    "Too many failed attempts — try again later");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_"
                    + user.getStatus().name(), "This account is " + user.getStatus().name().toLowerCase());
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getEmail(), request.password()));
        } catch (BadCredentialsException e) {
            registerFailedAttempt(user);
            throw invalidCredentials();
        }
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(OffsetDateTime.now(ZoneOffset.UTC));
        userRepository.save(user);
        return issueTokensFor(user);
    }

    /**
     * Refresh rotation with reuse detection: presenting an already-revoked token
     * revokes every active token of the user (possible theft).
     */
    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshToken token = refreshTokens.findByRawToken(rawRefreshToken)
                .orElseThrow(AuthService::invalidRefresh);
        if (token.isRevoked()) {
            log.warn("Refresh token reuse detected for user {}", token.getUser().getId());
            refreshTokens.revokeAllForUser(token.getUser().getId());
            throw invalidRefresh();
        }
        if (token.getExpiresAt().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw invalidRefresh();
        }
        User user = userRepository.findById(token.getUser().getId())
                .orElseThrow(AuthService::invalidRefresh);
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw invalidRefresh();
        }
        RefreshTokenService.RefreshTokenIssue next = refreshTokens.rotate(user, token);
        return buildResponse(user, next.raw());
    }

    private AuthResponse issueTokensFor(User user) {
        RefreshTokenService.RefreshTokenIssue issue = refreshTokens.issue(user);
        return buildResponse(user, issue.raw());
    }

    private AuthResponse buildResponse(User user, String rawRefresh) {
        AppPrincipal principal = new AppPrincipal(user.getId(), user.getEmail(),
                user.getRoles().stream()
                        .map(r -> r.getName().name())
                        .collect(java.util.stream.Collectors.toSet()));
        String access = jwtService.generateAccessToken(principal);
        return new AuthResponse(
                access,
                rawRefresh,
                jwtService.accessTokenTtlMinutes() * 60,
                UserMapper.toDto(user));
    }

    private void registerFailedAttempt(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= securityProperties.lockoutThreshold()) {
            user.setLockedUntil(OffsetDateTime.now(ZoneOffset.UTC)
                    .plus(securityProperties.lockoutMinutes(), ChronoUnit.MINUTES));
            log.warn("Account {} locked after {} failed logins", user.getEmail(), attempts);
        }
        userRepository.save(user);
    }

    private static BusinessException invalidCredentials() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Email or password is incorrect");
    }

    private static BusinessException invalidRefresh() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                "Refresh token is invalid, expired or revoked");
    }
}
