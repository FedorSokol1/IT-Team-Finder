package ru.sfedu.itteamfinder.data;

import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Identifiable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Метаданные сущности, полученные посредством рефлексии.
 * Используются обобщёнными CSV-, XML- и JDBC-провайдерами.
 *
 * @param <T> тип сущности
 */
public final class EntityMetadata<T extends Identifiable> {

    private final Class<T> entityClass;
    private final List<Field> fields;
    private final Map<String, Field> fieldsByName;

    private EntityMetadata(Class<T> entityClass) {
        this.entityClass = entityClass;
        this.fields = collectFields(entityClass);
        Map<String, Field> byName = new LinkedHashMap<>();
        for (Field field : fields) {
            byName.put(field.getName(), field);
        }
        this.fieldsByName = Collections.unmodifiableMap(byName);
    }

    /**
     * Создаёт метаданные для указанного класса сущности.
     *
     * @param entityClass класс сущности
     * @param <T> тип сущности
     * @return метаданные
     */
    public static <T extends Identifiable> EntityMetadata<T> of(Class<T> entityClass) {
        return new EntityMetadata<>(entityClass);
    }

    private static List<Field> collectFields(Class<?> type) {
        List<Class<?>> hierarchy = new ArrayList<>();
        Class<?> current = type;
        while (current != null && current != Object.class) {
            hierarchy.add(0, current);
            current = current.getSuperclass();
        }
        List<Field> result = new ArrayList<>();
        for (Class<?> clazz : hierarchy) {
            for (Field field : clazz.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()) {
                    continue;
                }
                field.setAccessible(true);
                result.add(field);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public Class<T> getEntityClass() {
        return entityClass;
    }

    public List<Field> getFields() {
        return fields;
    }

    public Field getField(String name) {
        Field field = fieldsByName.get(name);
        if (field == null) {
            throw new DataAccessException("Поле '" + name + "' не найдено в классе " + entityClass.getName());
        }
        return field;
    }

    public String tableName() {
        return toSnakeCase(entityClass.getSimpleName());
    }

    public String columnName(Field field) {
        String name = field.getName();
        if ("role".equals(name)) {
            return "role_name";
        }
        return toSnakeCase(name);
    }

    public List<String> columnNames() {
        List<String> result = new ArrayList<>();
        for (Field field : fields) {
            result.add(columnName(field));
        }
        return result;
    }

    public String jdbcType(Field field) {
        Class<?> type = field.getType();
        if (type == UUID.class) {
            return "VARCHAR(36)";
        }
        if (type == String.class) {
            return "VARCHAR(1000)";
        }
        if (type == int.class || type == Integer.class) {
            return "INTEGER";
        }
        if (type == LocalDate.class) {
            return "DATE";
        }
        if (type == LocalDateTime.class) {
            return "TIMESTAMP";
        }
        if (type.isEnum()) {
            return "VARCHAR(50)";
        }
        throw new DataAccessException("Неподдерживаемый тип поля для JDBC: " + type.getName());
    }

    public T newInstance() {
        try {
            Constructor<T> constructor = entityClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new DataAccessException("Не удалось создать экземпляр " + entityClass.getName(), ex);
        }
    }

    public Object getValue(T entity, Field field) {
        try {
            return field.get(entity);
        } catch (IllegalAccessException ex) {
            throw new DataAccessException("Не удалось прочитать поле " + field.getName(), ex);
        }
    }

    public void setValue(T entity, Field field, Object value) {
        try {
            field.set(entity, value);
        } catch (IllegalAccessException ex) {
            throw new DataAccessException("Не удалось записать поле " + field.getName(), ex);
        }
    }

    public Map<String, Object> toMap(T entity) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Field field : fields) {
            result.put(field.getName(), getValue(entity, field));
        }
        return result;
    }

    public static String toSnakeCase(String value) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isUpperCase(ch)) {
                if (i > 0) {
                    builder.append('_');
                }
                builder.append(Character.toLowerCase(ch));
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }
}
