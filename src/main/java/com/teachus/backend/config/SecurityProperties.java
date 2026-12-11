package com.teachus.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "teachus.security")
public class SecurityProperties {

    private BruteForce bruteForce = new BruteForce();
    private Cors cors = new Cors();

    @Getter
    @Setter
    public static class BruteForce {
        private int maxAttempts = 5;
        private int lockMinutes = 15;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:3000", "http://10.0.2.2:8080"));
    }
}