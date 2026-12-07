package vn.edu.qlsv.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Đọc .env UTF-8; biến môi trường hệ điều hành được ưu tiên. Không nội suy mật khẩu. */
public final class EnvironmentConfig {
    private EnvironmentConfig() { }

    public static DatabaseConfig load() throws IOException {
        return load(Path.of(".env"), System.getenv());
    }

    public static DatabaseConfig load(Path file, Map<String, String> environment) throws IOException {
        return database(readSettings(file, environment));
    }

    public static String setting(String key, String fallback) throws IOException {
        return readSettings(Path.of(".env"), System.getenv()).getOrDefault(key, fallback);
    }

    private static Map<String, String> readSettings(Path file, Map<String, String> environment) throws IOException {
        Map<String, String> settings = new HashMap<>();
        if (Files.exists(file)) {
            int number = 0;
            for (String original : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                number++;
                String line = original.replace("\uFEFF", "").trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int separator = line.indexOf('=');
                if (separator <= 0) throw new IllegalArgumentException("Dòng " + number + " trong .env phải có dạng TEN_BIEN=gia_tri.");
                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();
                if (value.startsWith("\"") || value.startsWith("'")) {
                    if (value.length() < 2 || value.charAt(value.length() - 1) != value.charAt(0))
                        throw new IllegalArgumentException("Dấu nháy chưa đóng ở dòng " + number + " trong .env.");
                    value = value.substring(1, value.length() - 1);
                }
                settings.put(key, value);
            }
        }
        for (String key : List.of("DB_HOST", "DB_PORT", "DB_NAME", "DB_USER", "DB_PASSWORD", "APP_ADMIN_USERNAME", "APP_ADMIN_NAME", "APP_ADMIN_PASSWORD")) {
            if (environment.containsKey(key)) settings.put(key, environment.get(key));
        }
        return settings;
    }

    private static DatabaseConfig database(Map<String, String> settings) {
        String host = settings.getOrDefault("DB_HOST", "localhost");
        String database = settings.getOrDefault("DB_NAME", "quan_ly_sinh_vien");
        String user = settings.getOrDefault("DB_USER", "root");
        if (!host.matches("[a-zA-Z0-9.-]+") || !database.matches("[a-zA-Z0-9_]+") || user.isBlank())
            throw new IllegalArgumentException("DB_HOST, DB_NAME hoặc DB_USER trong .env không hợp lệ.");
        int port;
        try {
            port = Integer.parseInt(settings.getOrDefault("DB_PORT", "3306"));
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("DB_PORT trong .env phải từ 1 đến 65535.");
        }
        if (!settings.containsKey("DB_PASSWORD"))
            throw new IllegalArgumentException("Chưa có cấu hình cơ sở dữ liệu. Tạo .env từ .env.example và điền DB_PASSWORD.");
        return new DatabaseConfig(host, port, database, user, settings.get("DB_PASSWORD"));
    }
}
