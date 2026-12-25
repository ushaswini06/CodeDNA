package com.codedna.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Excludes UserDetailsServiceAutoConfiguration because CodeDNA uses its own
 * PostgreSQL-backed AuthService + BCrypt + stateless JWT filter rather than
 * Spring Boot's default generated in-memory user.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class CodeDnaBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeDnaBackendApplication.class, args);
    }
}
