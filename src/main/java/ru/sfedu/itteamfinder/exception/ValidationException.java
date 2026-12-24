package ru.sfedu.itteamfinder.exception;

/**
 * Исключение нарушения правил валидации или бизнес-ограничений.
 */
public class ValidationException extends ItTeamFinderException {

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
