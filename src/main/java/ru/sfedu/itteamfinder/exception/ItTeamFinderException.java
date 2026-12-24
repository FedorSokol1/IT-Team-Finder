package ru.sfedu.itteamfinder.exception;

/**
 * Базовое проверяемое (unchecked) исключение библиотеки IT Team Finder.
 */
public class ItTeamFinderException extends RuntimeException {

    public ItTeamFinderException(String message) {
        super(message);
    }

    public ItTeamFinderException(String message, Throwable cause) {
        super(message, cause);
    }
}
