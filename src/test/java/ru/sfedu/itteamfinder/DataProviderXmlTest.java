package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.data.DataProviderRegistry;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.data.xml.DataProviderXml;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Department;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты CRUD-провайдера XML (JAXB).
 */
class DataProviderXmlTest extends AbstractDataProviderTest {

    @Override
    protected StorageType storageType() {
        return StorageType.XML;
    }

    @Test
    void xmlFileHasRecordsRootAndEntityElements() throws Exception {
        DataProviderRegistry registry = registry();
        Department first = TestEntities.department();
        Department second = new Department(java.util.UUID.randomUUID(), "Аналитика", "Описание");
        registry.get(Department.class).saveRecord(first);
        registry.get(Department.class).saveRecord(second);
        Path file = tempDir.resolve("xml").resolve("Department.xml");
        assertTrue(Files.exists(file));
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(content.contains("<records>"));
        assertTrue(content.contains("<department>"));
        assertTrue(content.contains(first.getId().toString()));
        assertTrue(content.contains("Аналитика"));
        assertEquals(2, registry.get(Department.class).getAllRecords().size());
        assertEquals(first, registry.get(Department.class).getRecordById(first.getId()).orElseThrow());
    }

    @Test
    void malformedXmlThrowsDataAccessException() throws Exception {
        DataProviderRegistry registry = registry();
        registry.get(Department.class).saveRecord(TestEntities.department());
        Path file = tempDir.resolve("xml").resolve("Department.xml");
        Files.write(file, "<records><department>".getBytes(StandardCharsets.UTF_8));
        DataProviderXml<Department> provider = new DataProviderXml<>(Department.class, tempDir.resolve("xml"));
        provider.initDataSource();
        assertThrows(DataAccessException.class, provider::getAllRecords);
    }

    @Test
    void invalidRootElementThrowsDataAccessException() throws Exception {
        DataProviderRegistry registry = registry();
        registry.get(Department.class).saveRecord(TestEntities.department());
        Path file = tempDir.resolve("xml").resolve("Department.xml");
        Files.write(file, "<wrongRoot/>".getBytes(StandardCharsets.UTF_8));
        DataProviderXml<Department> provider = new DataProviderXml<>(Department.class, tempDir.resolve("xml"));
        assertThrows(DataAccessException.class, provider::getAllRecords);
    }
}
