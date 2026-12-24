package ru.sfedu.itteamfinder.exception;

/**
 * Исключение отсутствия сущности с указанным идентификатором.
 */
public class EntityNotFoundException extends ItTeamFinderException {

    public EntityNotFoundException(String message) {
        super(message);
    }

    public EntityNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
