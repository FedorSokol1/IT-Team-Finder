package ru.sfedu.itteamfinder.config;

import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Типизированный доступ к переменным окружения приложения.
 */
public class AppConfig {

    private final Map<String, String> values;

    /**
     * Создаёт конфигурацию на основе плоской карты параметров.
     *
     * @param values параметры конфигурации
     */
    public AppConfig(Map<String, String> values) {
        this.values = values == null ? new LinkedHashMap<>() : new LinkedHashMap<>(values);
    }

    /**
     * Загружает конфигурацию из файла, формат определяется по расширению.
     *
     * @param path путь к файлу
     * @return загруженная конфигурация
     */
    public static AppConfig load(Path path) {
        return ConfigUtils.load(path);
    }

    /**
     * Возвращает значение параметра или значение по умолчанию.
     *
     * @param key ключ параметра
     * @param defaultValue значение по умолчанию
     * @return значение параметра
     */
    public String getString(String key, String defaultValue) {
        String value = values.get(key);
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    /**
     * Возвращает обязательное значение параметра.
     *
     * @param key ключ параметра
     * @return значение параметра
     * @throws ConfigurationException если параметр отсутствует
     */
    public String getRequiredString(String key) {
        String value = values.get(key);
        if (value == null || value.trim().isEmpty()) {
            throw new ConfigurationException("Не задан обязательный параметр конфигурации: " + key);
        }
        return value.trim();
    }

    /**
     * Возвращает целочисленный параметр или значение по умолчанию.
     *
     * @param key ключ параметра
     * @param defaultValue значение по умолчанию
     * @return целое значение
     */
    public int getInt(String key, int defaultValue) {
        String value = values.get(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new ConfigurationException("Параметр '" + key + "' должен быть целым числом: " + value, ex);
        }
    }

    /**
     * Возвращает логический параметр или значение по умолчанию.
     *
     * @param key ключ параметра
     * @param defaultValue значение по умолчанию
     * @return логическое значение
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = values.get(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }

    /**
     * Возвращает список строк. Поддерживаются как скалярные значения через запятую,
     * так и индексированные ключи {@code key[0]}, {@code key[1]} (YAML/XML).
     *
     * @param key ключ параметра
     * @return список строк
     */
    public List<String> getList(String key) {
        String scalar = values.get(key);
        if (scalar != null && !scalar.trim().isEmpty()) {
            String[] parts = scalar.split(",");
            List<String> result = new ArrayList<>();
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
            return result;
        }
        List<String> result = new ArrayList<>();
        int index = 0;
        while (values.containsKey(key + "[" + index + "]")) {
            result.add(values.get(key + "[" + index + "]"));
            index++;
        }
        return result;
    }

    /**
     * Возвращает ассоциативный массив «целое число — строка» из ключей вида
     * {@code key.1}, {@code key.2} и т. д.
     *
     * @param key ключ параметра
     * @return отсортированная по ключу карта
     */
    public Map<Integer, String> getIntKeyMap(String key) {
        String prefix = key + ".";
        TreeMap<Integer, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (entry.getKey().startsWith(prefix)) {
                String suffix = entry.getKey().substring(prefix.length());
                try {
                    sorted.put(Integer.parseInt(suffix), entry.getValue());
                } catch (NumberFormatException ignored) {
                    // Ключи, не являющиеся числами, не относятся к Map<Integer, String>.
                }
            }
        }
        return new LinkedHashMap<>(sorted);
    }

    /**
     * Проверяет наличие параметра.
     *
     * @param key ключ
     * @return true, если параметр задан
     */
    public boolean hasKey(String key) {
        return values.containsKey(key);
    }

    /**
     * Возвращает неизменяемую карту всех параметров.
     *
     * @return параметры конфигурации
     */
    public Map<String, String> asMap() {
        return Collections.unmodifiableMap(values);
    }

    /**
     * Возвращает значение по ключу, используемому в предметной области.
     *
     * @param key ключ
     * @return строковое значение или null
     */
    public String getRaw(String key) {
        return values.get(key);
    }

    /**
     * Возвращает тип активного хранилища из конфигурации.
     *
     * @return значение {@code storage.type} или значение по умолчанию
     */
    public String getStorageType() {
        return getString(Constants.STORAGE_TYPE, Constants.DEFAULT_STORAGE_TYPE);
    }
}
