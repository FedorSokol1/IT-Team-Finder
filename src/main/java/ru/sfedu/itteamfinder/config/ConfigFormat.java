package ru.sfedu.itteamfinder.config;

import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Поддерживаемые форматы файлов переменных окружения.
 */
public enum ConfigFormat {
    PROPERTIES,
    YAML,
    XML;

    /**
     * Определяет формат конфигурации по расширению имени файла.
     *
     * @param path путь к файлу
     * @return формат конфигурации
     * @throws ConfigurationException если расширение не поддерживается
     */
    public static ConfigFormat detect(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".properties") || name.endsWith(".property")) {
            return PROPERTIES;
        }
        if (name.endsWith(".yml") || name.endsWith(".yaml")) {
            return YAML;
        }
        if (name.endsWith(".xml")) {
            return XML;
        }
        throw new ConfigurationException("Неподдерживаемый формат файла конфигурации: " + path);
    }
}
