package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.data.DataProviderFactory;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.data.jdbc.DataProviderJdbc;
import ru.sfedu.itteamfinder.data.jdbc.DatabasePlatform;
import ru.sfedu.itteamfinder.exception.ConfigurationException;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Assignment;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты CRUD-провайдера JDBC (HSQLDB в памяти) и переключения платформы СУБД.
 */
class DataProviderJdbcTest extends AbstractDataProviderTest {

    @Override
    protected StorageType storageType() {
        return StorageType.JDBC;
    }

    @Test
    void platformCanBeSwitchedThroughConfiguration() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(Constants.STORAGE_TYPE, "jdbc");
        values.put(Constants.DB_PLATFORM, "mysql");
        values.put(Constants.DB_URL, "jdbc:mysql://localhost:3306/itteamfinder");
        values.put(Constants.DB_USER, "root");
        values.put(Constants.DB_PASSWORD, "secret");
        AppConfig mysqlConfig = new AppConfig(values);

        DataProviderJdbc<Assignment> provider = (DataProviderJdbc<Assignment>) DataProviderFactory
                .create(StorageType.JDBC, Assignment.class, mysqlConfig);
        assertNotNull(provider);
        assertEquals("jdbc:mysql://localhost:3306/itteamfinder", provider.getUrl());
        assertEquals(DatabasePlatform.MYSQL, DatabasePlatform.fromString("MYSQL"));
        assertEquals(DatabasePlatform.HSQLDB, DatabasePlatform.fromString("hsqldb"));
        assertThrows(ConfigurationException.class, () -> DatabasePlatform.fromString("oracle"));
    }

    @Test
    void mysqlUnavailableThrowsDataAccessException() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(Constants.STORAGE_TYPE, "jdbc");
        values.put(Constants.DB_PLATFORM, "mysql");
        values.put(Constants.DB_URL, "jdbc:mysql://localhost:1/absent_db?connectTimeout=300");
        values.put(Constants.DB_USER, "root");
        values.put(Constants.DB_PASSWORD, "");
        AppConfig mysqlConfig = new AppConfig(values);
        @SuppressWarnings("unchecked")
        DataProviderJdbc<Assignment> provider = (DataProviderJdbc<Assignment>) DataProviderFactory
                .create(StorageType.JDBC, Assignment.class, mysqlConfig);
        assertThrows(DataAccessException.class, provider::initDataSource);
    }

    @Test
    void assignmentRoleColumnIsNamedRoleName() {
        Assignment assignment = new Assignment(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "Техлид", LocalDate.now(), LocalDate.now().plusDays(10));
        @SuppressWarnings("unchecked")
        DataProviderJdbc<Assignment> provider = (DataProviderJdbc<Assignment>) registry().get(Assignment.class);
        provider.initDataSource();
        provider.saveRecord(assignment);
        assertTrue(provider.getRecordById(assignment.getId()).isPresent());
        assertEquals("Техлид", provider.getRecordById(assignment.getId()).orElseThrow().getRole());
    }
}
