package ru.sfedu.itteamfinder.config;

import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Чтение переменных окружения из файла формата .properties.
 */
public class PropertiesConfigReader implements ConfigReader {

    @Override
    public Map<String, String> read(Path path) {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path);
             Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException ex) {
            throw new ConfigurationException("Не удалось прочитать properties-конфигурацию: " + path, ex);
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (String name : properties.stringPropertyNames()) {
            result.put(name, properties.getProperty(name));
        }
        return result;
    }
}
