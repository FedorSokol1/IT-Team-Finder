package ru.sfedu.itteamfinder.data.jdbc;

import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.util.Locale;

/**
 * Поддерживаемые платформы реляционных СУБД.
 */
public enum DatabasePlatform {
    HSQLDB("org.hsqldb.jdbc.JDBCDriver",
            "jdbc:hsqldb:file:./data/itteamfinder;shutdown=true"),
    MYSQL("com.mysql.cj.jdbc.Driver",
            "jdbc:mysql://localhost:3306/itteamfinder?useSSL=false&serverTimezone=UTC&characterEncoding=UTF-8");

    private final String driverClass;
    private final String defaultUrl;

    DatabasePlatform(String driverClass, String defaultUrl) {
        this.driverClass = driverClass;
        this.defaultUrl = defaultUrl;
    }

    public String getDriverClass() {
        return driverClass;
    }

    public String getDefaultUrl() {
        return defaultUrl;
    }

    /**
     * Разбирает название платформы из конфигурации.
     *
     * @param value значение параметра db.platform
     * @return платформа БД
     */
    public static DatabasePlatform fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return HSQLDB;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("HSQL".equals(normalized) || "HSQLDB".equals(normalized)) {
            return HSQLDB;
        }
        if ("MYSQL".equals(normalized)) {
            return MYSQL;
        }
        throw new ConfigurationException("Неподдерживаемая платформа БД: " + value);
    }
}
