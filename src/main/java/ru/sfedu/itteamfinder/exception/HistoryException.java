package ru.sfedu.itteamfinder.exception;

/**
 * Исключение преобразования данных или записи истории изменений.
 */
public class HistoryException extends ItTeamFinderException {

    public HistoryException(String message) {
        super(message);
    }

    public HistoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
