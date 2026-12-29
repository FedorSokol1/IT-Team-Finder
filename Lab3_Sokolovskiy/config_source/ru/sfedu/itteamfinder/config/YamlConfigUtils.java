package ru.sfedu.itteamfinder.config;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Утилита для работы с YAML-конфигурацией.
 */
public final class YamlConfigUtils {

    private YamlConfigUtils() {
    }

    /**
     * Загружает YAML-конфигурацию.
     *
     * @param path путь к файлу
     * @return конфигурация
     */
    public static AppConfig load(Path path) {
        return new AppConfig(new YamlConfigReader().read(path));
    }

    /**
     * Читает список строк по ключу.
     *
     * @param path путь к файлу
     * @param key ключ параметра
     * @return список строк
     */
    public static List<String> readList(Path path, String key) {
        return load(path).getList(key);
    }

    /**
     * Читает отображение целое число → строка по ключу.
     *
     * @param path путь к файлу
     * @param key ключ параметра
     * @return карта значений
     */
    public static Map<Integer, String> readMap(Path path, String key) {
        return load(path).getIntKeyMap(key);
    }
}
