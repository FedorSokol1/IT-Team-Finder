package ru.sfedu.itteamfinder.data;

import ru.sfedu.itteamfinder.exception.DataAccessException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Преобразование значений полей сущностей в текст CSV и обратно.
 */
public final class FieldValueConverter {

    private FieldValueConverter() {
    }

    /**
     * Преобразует значение поля в текстовое представление для CSV-файла.
     *
     * @param value значение
     * @return строковое представление (пустая строка для null)
     */
    public static String toText(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Enum<?>) {
            return ((Enum<?>) value).name();
        }
        return value.toString();
    }

    /**
     * Преобразует текстовое значение CSV в значение поля заданного типа.
     *
     * @param text текст из CSV
     * @param type требуемый тип поля
     * @param fieldName имя поля для диагностики
     * @return значение поля
     */
    public static Object fromText(String text, Class<?> type, String fieldName) {
        boolean empty = text == null || text.trim().isEmpty();
        try {
            if (type == String.class) {
                return text;
            }
            if (type == UUID.class) {
                return empty ? null : UUID.fromString(text.trim());
            }
            if (type == int.class || type == Integer.class) {
                return empty ? 0 : Integer.parseInt(text.trim());
            }
            if (type == LocalDate.class) {
                return empty ? null : LocalDate.parse(text.trim());
            }
            if (type == LocalDateTime.class) {
                return empty ? null : LocalDateTime.parse(text.trim());
            }
            if (type.isEnum()) {
                if (empty) {
                    return null;
                }
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object enumValue = Enum.valueOf((Class<? extends Enum>) type, text.trim());
                return enumValue;
            }
        } catch (RuntimeException ex) {
            throw new DataAccessException("Некорректное значение поля '" + fieldName + "': " + text, ex);
        }
        throw new DataAccessException("Неподдерживаемый тип поля " + type.getName() + " для поля " + fieldName);
    }
}
