package ru.sfedu.itteamfinder.config;

import java.nio.file.Path;
import java.util.Map;

/**
 * Контракт чтения переменных окружения из файла определённого формата.
 */
public interface ConfigReader {

    /**
     * Читает файл конфигурации и возвращает плоское представление «ключ — значение».
     *
     * @param path путь к файлу
     * @return карта параметров конфигурации
     */
    Map<String, String> read(Path path);
}
