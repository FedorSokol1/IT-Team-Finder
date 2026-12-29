package ru.sfedu.itteamfinder.config;

import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Фабрика чтения конфигурации: выбирает нужный ридер по расширению файла
 * и поддерживает загрузку пути из системного свойства JVM {@code config.path}.
 */
public final class ConfigUtils {

    private ConfigUtils() {
    }

    /**
     * Загружает конфигурацию из файла с автоопределением формата.
     *
     * @param path путь к файлу
     * @return конфигурация приложения
     */
    public static AppConfig load(Path path) {
        ConfigFormat format = ConfigFormat.detect(path);
        return load(path, format);
    }

    /**
     * Загружает конфигурацию из файла в заданном формате.
     *
     * @param path путь к файлу
     * @param format формат конфигурации
     * @return конфигурация приложения
     */
    public static AppConfig load(Path path, ConfigFormat format) {
        if (path == null) {
            throw new ConfigurationException("Путь к файлу конфигурации не задан");
        }
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new ConfigurationException("Файл конфигурации не найден: " + path);
        }
        ConfigReader reader;
        switch (format) {
            case PROPERTIES:
                reader = new PropertiesConfigReader();
                break;
            case YAML:
                reader = new YamlConfigReader();
                break;
            case XML:
                reader = new XmlConfigReader();
                break;
            default:
                throw new ConfigurationException("Неподдерживаемый формат конфигурации: " + format);
        }
        return new AppConfig(reader.read(path));
    }

    /**
     * Загружает конфигурацию по пути из системного свойства JVM {@code config.path}.
     * Если свойство не задано, последовательно проверяются файлы
     * {@code environment.properties}, {@code environment.property} и ресурс classpath.
     *
     * @return конфигурация приложения
     */
    public static AppConfig loadDefault() {
        String configured = System.getProperty(Constants.CONFIG_PATH_PROPERTY);
        if (configured != null && !configured.trim().isEmpty()) {
            Path path = Paths.get(configured.trim());
            if (!Files.exists(path) && !path.isAbsolute()) {
                Path inProject = Paths.get(System.getProperty("user.dir")).resolve(path);
                if (Files.exists(inProject)) {
                    path = inProject;
                }
            }
            return load(path);
        }
        Path primary = Paths.get(Constants.DEFAULT_CONFIG_PATH);
        if (Files.exists(primary)) {
            return load(primary);
        }
        Path legacy = Paths.get(Constants.LEGACY_CONFIG_PATH);
        if (Files.exists(legacy)) {
            return load(legacy);
        }
        return loadFromClasspath();
    }

    private static AppConfig loadFromClasspath() {
        ClassLoader loader = ConfigUtils.class.getClassLoader();
        try (InputStream stream = loader.getResourceAsStream(Constants.DEFAULT_CONFIG_PATH)) {
            if (stream == null) {
                throw new ConfigurationException("Конфигурация не найдена: укажите -D"
                        + Constants.CONFIG_PATH_PROPERTY + "=<путь к файлу>");
            }
            Properties properties = new Properties();
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            Map<String, String> values = new LinkedHashMap<>();
            for (String name : properties.stringPropertyNames()) {
                values.put(name, properties.getProperty(name));
            }
            return new AppConfig(values);
        } catch (IOException ex) {
            throw new ConfigurationException("Не удалось загрузить конфигурацию из classpath", ex);
        }
    }
}
