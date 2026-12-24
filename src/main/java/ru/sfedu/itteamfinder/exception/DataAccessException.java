package ru.sfedu.itteamfinder.exception;

/**
 * Исключение ошибки доступа к источнику данных или файловой системе.
 */
public class DataAccessException extends ItTeamFinderException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
