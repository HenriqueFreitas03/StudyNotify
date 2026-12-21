package org.example.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EnvLoaderTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    @AfterEach
    void clearProperties() {
        System.clearProperty("SPRING_PROFILES_ACTIVE");
        System.clearProperty("spring.profiles.active");
    }

    @Test
    void explicitSpringProfileIsNotOverwrittenByDotEnv() throws IOException {
        Path env = writeEnv("SPRING_PROFILES_ACTIVE=dev");
        System.setProperty("spring.profiles.active", "prod");

        EnvLoader.load(env);

        assertEquals("prod", System.getProperty("spring.profiles.active"));
        assertNull(System.getProperty("SPRING_PROFILES_ACTIVE"));
    }

    @Test
    void profileFromDotEnvIsAppliedWhenMissing() throws IOException {
        Path env = writeEnv("SPRING_PROFILES_ACTIVE=dev");

        EnvLoader.load(env);

        assertEquals("dev", System.getProperty("spring.profiles.active"));
    }

    private Path writeEnv(String... lines) throws IOException {
        Path env = tempDir.resolve(".env");
        Files.write(env, List.of(lines));
        return env;
    }
}
