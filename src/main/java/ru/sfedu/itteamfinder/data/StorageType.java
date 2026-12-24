package ru.sfedu.itteamfinder.data;

import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.util.Locale;

/**
 * Тип активного хранилища данных.
 */
public enum StorageType {
    CSV,
    XML,
    JDBC,
    MEMORY;

    /**
     * Разбирает строковое обозначение типа хранилища.
     *
     * @param value значение из конфигурации или аргументов CLI
     * @return тип хранилища
     */
    public static StorageType fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new ConfigurationException("Не задан тип хранилища (storage.type)");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("HSQLDB".equals(normalized) || "MYSQL".equals(normalized) || "SQL".equals(normalized)) {
            return JDBC;
        }
        try {
            return StorageType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new ConfigurationException("Неизвестный тип хранилища: " + value, ex);
        }
    }
}
