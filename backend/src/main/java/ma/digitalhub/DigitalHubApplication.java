package ma.digitalhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * DigitalHub — multi-vendor digital products marketplace.
 * Modular monolith: each business module under ma.digitalhub.<module> owns its
 * entities/repositories/services; cross-module calls go through service interfaces.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class DigitalHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(DigitalHubApplication.class, args);
    }
}
