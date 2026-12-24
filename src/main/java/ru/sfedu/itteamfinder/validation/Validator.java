package ru.sfedu.itteamfinder.validation;

import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.exception.ValidationException;

import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Утилитный класс проверки входных данных и бизнес-правил.
 */
public final class Validator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validator() {
    }

    /**
     * Проверяет, что строка не null и не состоит из пробелов.
     *
     * @param value значение
     * @param field имя поля для сообщения об ошибке
     * @throws ValidationException если значение пустое
     */
    public static void requireNonBlank(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException("Поле '" + field + "' не должно быть пустым");
        }
    }

    /**
     * Проверяет, что значение не равно null.
     *
     * @param value значение
     * @param field имя поля
     * @throws ValidationException если значение null
     */
    public static void requireNotNull(Object value, String field) {
        if (value == null) {
            throw new ValidationException("Поле '" + field + "' обязательно для заполнения");
        }
    }

    /**
     * Проверяет корректность email по базовому шаблону.
     *
     * @param email адрес электронной почты
     * @throws ValidationException если адрес пустой или имеет неверный формат
     */
    public static void requireEmail(String email) {
        requireNonBlank(email, "email");
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new ValidationException("Некорректный формат email: " + email);
        }
    }

    /**
     * Проверяет, что целочисленное значение не отрицательно.
     *
     * @param value значение
     * @param field имя поля
     * @throws ValidationException если значение меньше нуля
     */
    public static void requireNonNegative(int value, String field) {
        if (value < 0) {
            throw new ValidationException("Поле '" + field + "' не может быть отрицательным: " + value);
        }
    }

    /**
     * Проверяет уровень владения навыком в диапазоне 1–5.
     *
     * @param level уровень навыка
     * @param field имя поля
     * @throws ValidationException если уровень вне диапазона
     */
    public static void requireSkillLevel(int level, String field) {
        if (level < Constants.MIN_SKILL_LEVEL || level > Constants.MAX_SKILL_LEVEL) {
            throw new ValidationException("Поле '" + field + "' должно быть в диапазоне "
                    + Constants.MIN_SKILL_LEVEL + "–" + Constants.MAX_SKILL_LEVEL + ": " + level);
        }
    }

    /**
     * Проверяет, что дата окончания не раньше даты начала.
     *
     * @param start дата начала
     * @param end дата окончания
     * @param fieldPrefix префикс имени периода
     * @throws ValidationException если даты отсутствуют или перепутаны
     */
    public static void requireDateRange(LocalDate start, LocalDate end, String fieldPrefix) {
        requireNotNull(start, fieldPrefix + "Start");
        requireNotNull(end, fieldPrefix + "End");
        if (end.isBefore(start)) {
            throw new ValidationException("Дата окончания не может быть раньше даты начала");
        }
    }

    /**
     * Проверяет, что идентификатор не равен null.
     *
     * @param id идентификатор
     * @param field имя поля
     * @throws ValidationException если идентификатор отсутствует
     */
    public static void requireId(UUID id, String field) {
        requireNotNull(id, field);
    }
}
