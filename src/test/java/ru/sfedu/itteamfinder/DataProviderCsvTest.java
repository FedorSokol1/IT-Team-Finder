package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.data.DataProviderRegistry;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.data.csv.DataProviderCsv;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Department;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты CRUD-провайдера CSV (OpenCSV).
 */
class DataProviderCsvTest extends AbstractDataProviderTest {

    @Override
    protected StorageType storageType() {
        return StorageType.CSV;
    }

    @Test
    void csvFileContainsEscapedQuotesAndCommas() throws Exception {
        DataProviderRegistry registry = registry();
        Department department = TestEntities.department();
        registry.get(Department.class).saveRecord(department);
        Path file = tempDir.resolve("csv").resolve("Department.csv");
        assertTrue(Files.exists(file));
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(content.startsWith("id,name,description"));
        assertTrue(content.contains("\"Backend-разработка; кавычки \"\"тест\"\"\""));
        assertEquals(department, registry.get(Department.class).getRecordById(department.getId()).orElseThrow());
    }

    @Test
    void corruptedCsvHeaderThrowsDataAccessException() throws Exception {
        DataProviderRegistry registry = registry();
        Department department = TestEntities.department();
        registry.get(Department.class).saveRecord(department);
        Path file = tempDir.resolve("csv").resolve("Department.csv");
        Files.write(file, "id,name\n1,Test\n".getBytes(StandardCharsets.UTF_8));

        DataProviderCsv<Department> provider = new DataProviderCsv<>(Department.class, tempDir.resolve("csv"));
        provider.initDataSource();
        assertThrows(DataAccessException.class, () -> provider.getAllRecords());
    }

    @Test
    void damagedCsvRowThrowsDataAccessException() throws Exception {
        DataProviderRegistry registry = registry();
        registry.get(Department.class).saveRecord(TestEntities.department());
        Path file = tempDir.resolve("csv").resolve("Department.csv");
        Files.write(file, ("id,name,description\n"
                + "550e8400-e29b-41d4-a716-446655440000,\"Незакрытая кавычка\n")
                .getBytes(StandardCharsets.UTF_8));
        DataProviderCsv<Department> provider = new DataProviderCsv<>(Department.class, tempDir.resolve("csv"));
        provider.initDataSource();
        assertThrows(DataAccessException.class, provider::getAllRecords);
    }
}
