package com.rpindustries.chemtrack.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class EnvironmentValidator {

    private final Environment environment;

    public EnvironmentValidator(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validateProductionEnvironment() {
        List<String> activeProfiles = Arrays.asList(environment.getActiveProfiles());
        boolean isDevOrTest = activeProfiles.contains("dev")
                || activeProfiles.contains("h2")
                || activeProfiles.contains("test");

        if (isDevOrTest) {
            return;
        }

        List<String> missing = new ArrayList<>();
        requireProp("spring.datasource.url", "CHEMTRACK_DB_URL", missing);
        requireProp("spring.datasource.username", "CHEMTRACK_DB_USER", missing);
        requireProp("spring.datasource.password", "CHEMTRACK_DB_PASSWORD", missing);
        requireProp("chemtrack.jwt.secret", "CHEMTRACK_JWT_SECRET", missing);

        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "Startup aborted: missing required production environment variables: "
                            + String.join(", ", missing)
                            + ". Set them or run with -Dspring.profiles.active=dev for local H2 development.");
        }
    }

    private void requireProp(String propKey, String envName, List<String> missing) {
        String val = environment.getProperty(propKey);
        if (val == null || val.isBlank()) {
            missing.add(envName);
        }
    }
}
