package ru.sfedu.itteamfinder.data.jdbc;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.data.EntityMetadata;
import ru.sfedu.itteamfinder.data.IDataProvider;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Identifiable;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Обобщённая реализация CRUD для реляционных СУБД через JDBC.
 * Поддерживает переключение платформы HSQLDB / MySQL через конфигурацию.
 *
 * @param <T> тип сущности
 */
public class DataProviderJdbc<T extends Identifiable> implements IDataProvider<T> {

    private static final Logger LOG = LogManager.getLogger(DataProviderJdbc.class);

    private final Class<T> entityClass;
    private final EntityMetadata<T> metadata;
    private final DatabasePlatform platform;
    private final String driverClass;
    private final String url;
    private final String user;
    private final String password;
    private boolean initialized;

    public DataProviderJdbc(Class<T> entityClass, DatabasePlatform platform, String driverClass,
                            String url, String user, String password) {
        this.entityClass = entityClass;
        this.metadata = EntityMetadata.of(entityClass);
        this.platform = platform == null ? DatabasePlatform.HSQLDB : platform;
        this.driverClass = driverClass == null || driverClass.trim().isEmpty()
                ? this.platform.getDriverClass() : driverClass.trim();
        this.url = url == null || url.trim().isEmpty() ? this.platform.getDefaultUrl() : url.trim();
        this.user = user == null ? "" : user;
        this.password = password == null ? "" : password;
    }

    @Override
    public synchronized void initDataSource() {
        try {
            Class.forName(driverClass);
            try (Connection connection = openConnection(); Statement statement = connection.createStatement()) {
                statement.execute(buildCreateTableSql());
            }
            initialized = true;
            LOG.debug("DataProviderJdbc[{}]: таблица '{}' инициализирована (url={})",
                    entityClass.getSimpleName(), metadata.tableName(), url);
        } catch (ClassNotFoundException ex) {
            LOG.error("DataProviderJdbc[{}]: JDBC-драйвер не найден: {}",
                    entityClass.getSimpleName(), driverClass, ex);
            throw new DataAccessException("JDBC-драйвер не найден: " + driverClass, ex);
        } catch (SQLException ex) {
            LOG.error("DataProviderJdbc[{}]: ошибка инициализации таблицы {}",
                    entityClass.getSimpleName(), metadata.tableName(), ex);
            throw new DataAccessException("Не удалось инициализировать таблицу " + metadata.tableName(), ex);
        }
    }

    private void ensureInitialized() {
        if (!initialized) {
            initDataSource();
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private String buildCreateTableSql() {
        StringBuilder sql = new StringBuilder("CREATE TABLE IF NOT EXISTS ");
        sql.append(metadata.tableName()).append(" (");
        List<Field> fields = metadata.getFields();
        for (int i = 0; i < fields.size(); i++) {
            Field field = fields.get(i);
            sql.append(metadata.columnName(field)).append(' ').append(metadata.jdbcType(field));
            if ("id".equals(field.getName())) {
                sql.append(" NOT NULL");
            }
            if (i < fields.size() - 1) {
                sql.append(", ");
            }
        }
        sql.append(", PRIMARY KEY (id))");
        return sql.toString();
    }

    private String selectColumns() {
        List<String> columns = metadata.columnNames();
        return String.join(", ", columns);
    }

    @Override
    public synchronized T saveRecord(T record) {
        ensureInitialized();
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя сохранить запись без идентификатора");
        }
        List<Field> fields = metadata.getFields();
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                placeholders.append(", ");
            }
            placeholders.append('?');
        }
        String sql = "INSERT INTO " + metadata.tableName() + " (" + selectColumns() + ") VALUES ("
                + placeholders + ")";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFields(statement, record, fields);
            statement.executeUpdate();
            LOG.debug("DataProviderJdbc[{}]: сохранена запись id={}", entityClass.getSimpleName(), record.getId());
            return record;
        } catch (SQLException ex) {
            LOG.error("DataProviderJdbc[{}]: ошибка сохранения записи id={}",
                    entityClass.getSimpleName(), record.getId(), ex);
            throw new DataAccessException("Не удалось сохранить запись в таблицу " + metadata.tableName(), ex);
        }
    }

    @Override
    public synchronized Optional<T> getRecordById(UUID id) {
        ensureInitialized();
        String sql = "SELECT " + selectColumns() + " FROM " + metadata.tableName() + " WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOG.error("DataProviderJdbc[{}]: ошибка чтения записи id={}",
                    entityClass.getSimpleName(), id, ex);
            throw new DataAccessException("Не удалось прочитать запись из таблицы " + metadata.tableName(), ex);
        }
    }

    @Override
    public synchronized List<T> getAllRecords() {
        ensureInitialized();
        String sql = "SELECT " + selectColumns() + " FROM " + metadata.tableName();
        List<T> result = new ArrayList<>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                result.add(mapRow(resultSet));
            }
            return result;
        } catch (SQLException ex) {
            LOG.error("DataProviderJdbc[{}]: ошибка чтения всех записей", entityClass.getSimpleName(), ex);
            throw new DataAccessException("Не удалось прочитать записи из таблицы " + metadata.tableName(), ex);
        }
    }

    @Override
    public synchronized T updateRecord(T record) {
        ensureInitialized();
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя обновить запись без идентификатора");
        }
        List<Field> fields = metadata.getFields();
        StringBuilder assignments = new StringBuilder();
        for (Field field : fields) {
            if ("id".equals(field.getName())) {
                continue;
            }
            if (assignments.length() > 0) {
                assignments.append(", ");
            }
            assignments.append(metadata.columnName(field)).append(" = ?");
        }
        String sql = "UPDATE " + metadata.tableName() + " SET " + assignments + " WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            for (Field field : fields) {
                if ("id".equals(field.getName())) {
                    continue;
                }
                bindValue(statement, index++, metadata.getValue(record, field), field);
            }
            statement.setString(index, record.getId().toString());
            int updated = statement.executeUpdate();
            if (updated == 0) {
                throw new DataAccessException("Запись с id=" + record.getId()
                        + " не найдена в таблице " + metadata.tableName());
            }
            LOG.debug("DataProviderJdbc[{}]: обновлена запись id={}", entityClass.getSimpleName(), record.getId());
            return record;
        } catch (DataAccessException ex) {
            throw ex;
        } catch (SQLException ex) {
            LOG.error("DataProviderJdbc[{}]: ошибка обновления записи id={}",
                    entityClass.getSimpleName(), record.getId(), ex);
            throw new DataAccessException("Не удалось обновить запись в таблице " + metadata.tableName(), ex);
        }
    }

    @Override
    public synchronized boolean deleteRecord(UUID id) {
        ensureInitialized();
        String sql = "DELETE FROM " + metadata.tableName() + " WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            boolean removed = statement.executeUpdate() > 0;
            LOG.debug("DataProviderJdbc[{}]: удаление id={}, результат={}",
                    entityClass.getSimpleName(), id, removed);
            return removed;
        } catch (SQLException ex) {
            LOG.error("DataProviderJdbc[{}]: ошибка удаления записи id={}",
                    entityClass.getSimpleName(), id, ex);
            throw new DataAccessException("Не удалось удалить запись из таблицы " + metadata.tableName(), ex);
        }
    }

    private void bindFields(PreparedStatement statement, T record, List<Field> fields) throws SQLException {
        int index = 1;
        for (Field field : fields) {
            bindValue(statement, index++, metadata.getValue(record, field), field);
        }
    }

    private void bindValue(PreparedStatement statement, int index, Object value, Field field)
            throws SQLException {
        Class<?> type = field.getType();
        if (value == null) {
            if (type == LocalDate.class) {
                statement.setNull(index, Types.DATE);
            } else {
                statement.setNull(index, Types.VARCHAR);
            }
        } else if (type == UUID.class) {
            statement.setString(index, value.toString());
        } else if (type == int.class || type == Integer.class) {
            statement.setInt(index, (Integer) value);
        } else if (type == LocalDate.class) {
            statement.setDate(index, Date.valueOf((LocalDate) value));
        } else if (type.isEnum()) {
            statement.setString(index, ((Enum<?>) value).name());
        } else {
            statement.setString(index, value.toString());
        }
    }

    private T mapRow(ResultSet resultSet) throws SQLException {
        T entity = metadata.newInstance();
        for (Field field : metadata.getFields()) {
            String column = metadata.columnName(field);
            Object value = readValue(resultSet, column, field.getType());
            metadata.setValue(entity, field, value);
        }
        return entity;
    }

    private Object readValue(ResultSet resultSet, String column, Class<?> type) throws SQLException {
        if (type == UUID.class) {
            String raw = resultSet.getString(column);
            return raw == null || raw.trim().isEmpty() ? null : UUID.fromString(raw.trim());
        }
        if (type == int.class || type == Integer.class) {
            return resultSet.getInt(column);
        }
        if (type == LocalDate.class) {
            Date date = resultSet.getDate(column);
            return date == null ? null : date.toLocalDate();
        }
        if (type.isEnum()) {
            String raw = resultSet.getString(column);
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object enumValue = Enum.valueOf((Class<? extends Enum>) type, raw.trim());
            return enumValue;
        }
        return resultSet.getString(column);
    }

    public String getUrl() {
        return url;
    }
}
