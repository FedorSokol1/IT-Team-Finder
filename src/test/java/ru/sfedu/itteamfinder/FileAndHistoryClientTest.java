package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты лабораторной работы по обработке ошибок (файловые операции)
 * и лабораторной работы по истории изменений (интеграция с API-клиентом).
 */
class FileAndHistoryClientTest extends TestBase {

    @Test
    void uploadAndLoadTextFilePositiveScenarios() throws Exception {
        Path file = tempDir.resolve("sample.txt");
        List<String> expectedLines = Arrays.asList("Первая строка", "Вторая строка", "Третья строка");
        byte[] bytes = String.join("\n", expectedLines).getBytes(StandardCharsets.UTF_8);
        Files.write(file, bytes);

        long uploaded = client.uploadFile(file.toString());
        assertEquals(bytes.length, uploaded);

        List<String> loaded = client.loadTextFile(file.toString(), 3, "Вторая");
        assertEquals(expectedLines, loaded);
        assertEquals(3, client.loadTextFile(file.toString(), -1, null).size());
        assertEquals(3, client.loadTextFile(file.toString(), 3, "").size());
    }

    @Test
    void uploadFileNegativeScenarios() throws Exception {
        assertThrows(ValidationException.class, () -> client.uploadFile(null));
        assertThrows(ValidationException.class, () -> client.uploadFile("  "));
        assertThrows(DataAccessException.class,
                () -> client.uploadFile(tempDir.resolve("missing.txt").toString()));
        Path directory = tempDir.resolve("folder");
        Files.createDirectories(directory);
        assertThrows(DataAccessException.class, () -> client.uploadFile(directory.toString()));
    }

    @Test
    void loadTextFileNegativeScenarios() throws Exception {
        Path file = tempDir.resolve("sample.txt");
        Files.write(file, "Строка один\nСтрока два\n".getBytes(StandardCharsets.UTF_8));

        assertThrows(ValidationException.class, () -> client.loadTextFile(null, 1, null));
        assertThrows(ValidationException.class, () -> client.loadTextFile(file.toString(), -2, null));
        assertThrows(DataAccessException.class,
                () -> client.loadTextFile(tempDir.resolve("missing.txt").toString(), 1, null));
        assertThrows(ValidationException.class, () -> client.loadTextFile(file.toString(), 5, null));
        assertThrows(ValidationException.class,
                () -> client.loadTextFile(file.toString(), 2, "Отсутствующая подстрока"));
        assertEquals(2, client.loadTextFile(file.toString(), 2, "Строка два").size());
    }

    @Test
    void historyContainsSuccessRecordsForCrudOperations() {
        Department created = department("Backend");
        client.updateDepartment(created.getId(), "Platform", "Новое описание");
        client.deleteDepartment(created.getId());
        client.getAllDepartments();

        List<HistoryContent> all = client.getAllHistory();
        assertEquals(3, all.size());
        assertTrue(all.stream().anyMatch(h -> h.getMethodName().equals("createDepartment")
                && h.getStatus() == HistoryStatus.SUCCESS && h.getClassName().equals("Department")));
        assertTrue(all.stream().anyMatch(h -> h.getMethodName().equals("updateDepartment")));
        assertTrue(all.stream().anyMatch(h -> h.getMethodName().equals("deleteDepartment")));

        HistoryContent createRecord = all.stream()
                .filter(h -> h.getMethodName().equals("createDepartment")).findFirst().orElseThrow();
        assertEquals("system", createRecord.getActor());
        assertNotNull(createRecord.getCreatedDate());
        assertNotNull(createRecord.getId());
        assertEquals("Backend", createRecord.getObject().get("name"));
        assertEquals(3, createRecord.getObject().size());

        assertEquals(3, client.getHistoryByClassName("Department").size());
        assertEquals(3, client.getHistoryForObject(created.getId()).size());
        assertEquals(3, client.getHistoryByStatus(HistoryStatus.SUCCESS).size());
        assertTrue(client.getHistoryByStatus(HistoryStatus.FAULT).isEmpty());
        assertEquals(createRecord, client.getHistoryById(createRecord.getId()).orElseThrow());
    }

    @Test
    void historyContainsFaultRecordForFailedOperation() {
        assertThrows(ValidationException.class, () -> client.createDepartment("", "Описание"));

        List<HistoryContent> faults = client.getHistoryByStatus(HistoryStatus.FAULT);
        assertEquals(1, faults.size());
        HistoryContent fault = faults.get(0);
        assertEquals("createDepartment", fault.getMethodName());
        assertEquals("Department", fault.getClassName());
        assertEquals("system", fault.getActor());
        assertEquals("ValidationException", fault.getObject().get("exception"));
        assertTrue(String.valueOf(fault.getObject().get("error")).contains("name"));

        Department department = department("Backend");
        assertThrows(ValidationException.class,
                () -> client.updateDepartment(department.getId(), "", "Описание"));
        List<HistoryContent> byObject = client.getHistoryForObject(department.getId());
        assertEquals(2, byObject.size());
        assertTrue(byObject.stream().anyMatch(h -> h.getStatus() == HistoryStatus.FAULT
                && h.getMethodName().equals("updateDepartment")));
        assertTrue(byObject.stream().anyMatch(h -> h.getStatus() == HistoryStatus.SUCCESS
                && h.getMethodName().equals("createDepartment")));
    }

    @Test
    void historyQueriesNegativeScenarios() {
        assertThrows(ValidationException.class, () -> client.getHistoryByClassName(null));
        assertThrows(ValidationException.class, () -> client.getHistoryByClassName(" "));
        assertThrows(ValidationException.class, () -> client.getHistoryForObject(null));
        assertThrows(ValidationException.class, () -> client.getHistoryByStatus(null));
        assertThrows(ValidationException.class, () -> client.getHistoryById(null));
        assertFalse(client.getHistoryById(UUID.randomUUID()).isPresent());
        assertTrue(client.getAllHistory().isEmpty());
    }

    @Test
    void clientGettersAndSystemInfoWork() {
        assertEquals(StorageType.MEMORY, client.getStorageType());
        assertNotNull(client.getConfig());
        assertNotNull(client.getService());
        assertNotNull(client.getHistoryService());
        assertEquals("system", client.getHistoryService().getActor());
        assertNotNull(client.getHistoryService().getConverter());
        assertNotNull(client.getHistoryService().getRepository());
        client.logBasicSystemInfo();
    }
}
