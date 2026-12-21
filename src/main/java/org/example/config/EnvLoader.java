package org.example.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public final class EnvLoader {

    private EnvLoader() {
    }

    public static void load() {
        load(Paths.get(".env"));
    }

    /** Visibilidade de pacote para testes; produção usa {@link #load()}. */
    static void load(Path envFile) {
        if (!Files.exists(envFile)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(envFile);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int idx = line.indexOf('=');
                if (idx <= 0) {
                    continue;
                }
                String key = line.substring(0, idx).trim();
                String value = line.substring(idx + 1).trim();
                if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                if (System.getenv(key) != null) {
                    continue;
                }
                if (System.getProperty(key) != null) {
                    continue;
                }
                // Nao sobrescreve um perfil definido explicitamente (ex.: -Dspring.profiles.active=prod).
                if ("SPRING_PROFILES_ACTIVE".equals(key)
                        && System.getProperty("spring.profiles.active") != null) {
                    continue;
                }
                System.setProperty(key, value);
                // Perfil Spring precisa da forma canonica quando vem do .env.
                if ("SPRING_PROFILES_ACTIVE".equals(key)) {
                    System.setProperty("spring.profiles.active", value);
                }
            }
        } catch (IOException ignored) {
        }
    }
}
