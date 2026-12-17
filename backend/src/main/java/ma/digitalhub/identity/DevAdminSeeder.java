package ma.digitalhub.identity;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.digitalhub.identity.repo.RoleRepository;
import ma.digitalhub.identity.repo.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Dev/docker convenience ONLY: creates the initial admin account from
 * environment variables so a fresh install has a working login. The password
 * comes from the environment, never from code. Production identity
 * provisioning is an explicit runbook step (rotate + enable 2FA in Increment 2).
 */
@Slf4j
@Configuration
@Profile({"dev", "docker"})
@RequiredArgsConstructor
public class DevAdminSeeder {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${INITIAL_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${INITIAL_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Bean
    public ApplicationRunner seedInitialAdmin() {
        return args -> {
            if (adminEmail == null || adminEmail.isBlank()
                    || adminPassword == null || adminPassword.isBlank()) {
                log.warn("INITIAL_ADMIN_EMAIL / INITIAL_ADMIN_PASSWORD not set — skipping admin bootstrap");
                return;
            }
            if (userRepository.existsByEmailIgnoreCase(adminEmail)) {
                log.info("Admin account already present, skipping bootstrap");
                return;
            }
            User admin = new User();
            admin.setEmail(adminEmail.trim().toLowerCase());
            admin.setFullName("Platform Administrator");
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            roleRepository.findByName(RoleName.ADMIN).ifPresent(r -> admin.getRoles().add(r));
            userRepository.save(admin);
            log.info("Bootstrap: initial admin account created for {}", adminEmail);
        };
    }
}
