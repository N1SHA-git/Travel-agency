package travelagency.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

/**
 * Настройки приложения из файла config.properties (относительный путь, рядом с программой).
 * Если файла нет - используются значения по умолчанию, поэтому приложение запускается и «из коробки».
 */
public final class AppConfig {

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load(Path file) {
        Properties properties = new Properties();
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file);
                 Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException("Не удалось прочитать файл настроек " + file, e);
            }
        }
        return new AppConfig(properties);
    }

    public String dbUrl() {
        return properties.getProperty("db.url", "jdbc:h2:file:./data/travel-agency");
    }

    public String dbUser() {
        return properties.getProperty("db.user", "sa");
    }

    public String dbPassword() {
        return properties.getProperty("db.password", "");
    }

    /** Через сколько часов неоплаченная путёвка отменяется автоматически. */
    public Duration unpaidBookingTtl() {
        return Duration.ofHours(positiveLong("booking.unpaid-ttl-hours", 48));
    }

    /** Период запуска фоновой задачи обслуживания. */
    public Duration schedulerPeriod() {
        return Duration.ofSeconds(positiveLong("scheduler.period-seconds", 60));
    }

    public Path logDirectory() {
        return Path.of(properties.getProperty("log.directory", "logs"));
    }

    private long positiveLong(String key, long defaultValue) {
        String raw = properties.getProperty(key);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            long value = Long.parseLong(raw.trim());
            if (value <= 0) {
                throw new IllegalStateException("Параметр " + key + " должен быть положительным числом");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Параметр " + key + " должен быть целым числом: " + raw, e);
        }
    }
}
