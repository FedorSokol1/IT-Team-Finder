package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.exception.HistoryException;
import ru.sfedu.itteamfinder.history.HistoryConverter;
import ru.sfedu.itteamfinder.model.ApplicationStatus;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты преобразования объектов в JSON/Map и обратно для истории изменений.
 */
class HistoryConverterTest extends TestBase {

    private final HistoryConverter converter = new HistoryConverter();

    @Test
    void entityConvertsToJsonAndMap() {
        UUID departmentId = UUID.randomUUID();
        Employee employee = new Employee(UUID.randomUUID(), "Петров Алексей", "petrov@example.com",
                "Backend-разработчик", 5, departmentId);
        Map<String, Object> map = converter.objectToMap(employee);
        assertEquals("Петров Алексей", map.get("fullName"));
        assertEquals("Backend-разработчик", map.get("position"));
        assertEquals(5, map.get("experienceYears"));
        assertEquals(departmentId.toString(), String.valueOf(map.get("departmentId")));

        String json = converter.toJson(employee);
        assertTrue(json.contains("\"fullName\":\"Петров Алексей\""));
        Employee restored = converter.fromJson(json, Employee.class);
        assertEquals(employee, restored);
    }

    @Test
    void historyContentWithSevenFieldsRoundTripsThroughMap() {
        Map<String, Object> object = new LinkedHashMap<>();
        object.put("id", UUID.randomUUID().toString());
        object.put("title", "Backend-разработчик");
        HistoryContent content = new HistoryContent(UUID.randomUUID(), "Vacancy",
                LocalDateTime.of(2026, 12, 18, 10, 15, 30), "tester", "createVacancy",
                object, HistoryStatus.SUCCESS);
        Map<String, Object> map = converter.objectToMap(content);
        assertEquals(7, map.size());
        assertTrue(map.containsKey("id"));
        assertTrue(map.containsKey("className"));
        assertTrue(map.containsKey("createdDate"));
        assertTrue(map.containsKey("actor"));
        assertTrue(map.containsKey("methodName"));
        assertTrue(map.containsKey("object"));
        assertTrue(map.containsKey("status"));
        HistoryContent restored = converter.mapToObject(map, HistoryContent.class);
        assertEquals(content, restored);
        assertEquals(HistoryStatus.SUCCESS, restored.getStatus());
    }

    @Test
    void jsonArrayToObjectListConvertsListOfMaps() {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("id", UUID.randomUUID().toString());
        first.put("vacancyId", UUID.randomUUID().toString());
        first.put("employeeId", UUID.randomUUID().toString());
        first.put("createdAt", "2026-12-18");
        first.put("status", "IN_REVIEW");
        Map<String, Object> second = new LinkedHashMap<>(first);
        second.put("id", UUID.randomUUID().toString());
        second.put("status", "ACCEPTED");
        List<ru.sfedu.itteamfinder.model.Application> applications =
                converter.jsonArrayToObjectList(Arrays.asList(first, second),
                        ru.sfedu.itteamfinder.model.Application.class);
        assertEquals(2, applications.size());
        assertEquals(ApplicationStatus.IN_REVIEW, applications.get(0).getStatus());
        assertEquals(ApplicationStatus.ACCEPTED, applications.get(1).getStatus());
        assertEquals("2026-12-18", applications.get(0).getCreatedAt().toString());
    }

    @Test
    void invalidJsonThrowsHistoryException() {
        assertThrows(HistoryException.class, () -> converter.jsonToMap("{not valid json"));
        assertThrows(HistoryException.class, () -> converter.fromJson("[]", HistoryContent.class));
    }

    @Test
    void nullObjectConvertsToEmptyMap() {
        Map<String, Object> map = converter.objectToMap(null);
        assertNotNull(map);
        assertTrue(map.isEmpty());
    }
}
