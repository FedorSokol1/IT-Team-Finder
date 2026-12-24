package ru.sfedu.itteamfinder.exception;

/**
 * Исключение загрузки или чтения конфигурации приложения.
 */
public class ConfigurationException extends ItTeamFinderException {

    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
