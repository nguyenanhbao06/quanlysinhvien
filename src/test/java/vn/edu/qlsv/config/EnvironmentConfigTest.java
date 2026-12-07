package vn.edu.qlsv.config;

import java.nio.file.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class EnvironmentConfigTest {
    @TempDir Path folder;
    private Path env(String text) throws Exception { return Files.writeString(folder.resolve(".env"), text); }
    @Test void loadsDefaultsAndPreservesSpecialPasswordCharacters() throws Exception {
        var config = EnvironmentConfig.load(env("DB_PASSWORD=abc#123=x\n"), Map.of());
        assertEquals("abc#123=x", config.password());
        assertEquals("quan_ly_sinh_vien", config.database());
        assertEquals(3306, config.port());
        assertFalse(config.toString().contains("abc#123=x"));
    }
    @Test void quotesPreserveSpacesAndBackslashes() throws Exception {
        assertEquals(" x#=\\ y ", EnvironmentConfig.load(env("DB_PASSWORD=\" x#=\\ y \""), Map.of()).password());
    }
    @Test void environmentOverridesFile() throws Exception {
        var config = EnvironmentConfig.load(env("DB_PASSWORD=file\nDB_PORT=3306"), Map.of("DB_PASSWORD", "environment", "DB_PORT", "3307"));
        assertEquals("environment", config.password());
        assertEquals(3307, config.port());
    }
    @Test void missingFileRequiresPasswordSetting() {
        assertThrows(IllegalArgumentException.class, () -> EnvironmentConfig.load(folder.resolve("missing"), Map.of()));
    }
    @Test void rejectsInvalidPortAndHost() throws Exception {
        Path invalidPort = env("DB_PASSWORD=\nDB_PORT=70000");
        assertThrows(IllegalArgumentException.class, () -> EnvironmentConfig.load(invalidPort, Map.of()));
        Path invalidHost = env("DB_PASSWORD=\nDB_HOST=localhost/other");
        assertThrows(IllegalArgumentException.class, () -> EnvironmentConfig.load(invalidHost, Map.of()));
    }
    @Test void errorDoesNotExposeMalformedSecretLine() throws Exception {
        Path file = env("DB_PASSWORD=\"private-value");
        var error = assertThrows(IllegalArgumentException.class, () -> EnvironmentConfig.load(file, Map.of()));
        assertFalse(error.getMessage().contains("private-value"));
    }
}
