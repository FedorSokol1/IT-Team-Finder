package ru.sfedu.itteamfinder;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.api.ItTeamFinderService;
import ru.sfedu.itteamfinder.exception.HistoryException;
import ru.sfedu.itteamfinder.history.FallbackHistoryRepository;
import ru.sfedu.itteamfinder.history.HistoryRepository;
import ru.sfedu.itteamfinder.history.HistoryService;
import ru.sfedu.itteamfinder.history.InMemoryHistoryRepository;
import ru.sfedu.itteamfinder.history.MongoHistoryRepository;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты лабораторной работы по истории изменений: репозиторий MongoDB
 * проверяется на встроенном в тесты сервере mongo-java-server, работающем
 * по сетевому протоколу MongoDB.
 */
class MongoHistoryRepositoryTest extends TestBase {

    private MongoServer server;
    private MongoHistoryRepository repository;

    @BeforeEach
    void startMongo() {
        server = new MongoServer(new MemoryBackend());
        InetSocketAddress address = server.bind();
        String uri = "mongodb://" + address.getHostString() + ":" + address.getPort();
        repository = new MongoHistoryRepository(uri, "itteamfinder_test", "history_test");
    }

    @AfterEach
    void stopMongo() {
        if (repository != null) {
            repository.close();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    private HistoryContent content(String className, String actor, HistoryStatus status, UUID objectId) {
        Map<String, Object> object = new LinkedHashMap<>();
        object.put("id", objectId.toString());
        object.put("name", "Объект " + className);
        return new HistoryContent(UUID.randomUUID(), className, LocalDateTime.now(),
                actor, "testMethod", object, status);
    }

    @Test
    void mongoRepositorySupportsCrudAndSearch() {
        UUID objectId = UUID.randomUUID();
        HistoryContent first = content("Department", "admin", HistoryStatus.SUCCESS, objectId);
        HistoryContent second = content("Employee", "recruiter", HistoryStatus.FAULT, objectId);
        HistoryContent third = content("Department", "admin", HistoryStatus.FAULT, UUID.randomUUID());

        repository.save(first);
        repository.save(second);
        repository.save(third);

        assertEquals(3, repository.count());
        Optional<HistoryContent> byId = repository.findById(first.getId());
        assertTrue(byId.isPresent());
        assertEquals(first.getId(), byId.get().getId());
        assertEquals("Department", byId.get().getClassName());
        assertEquals(HistoryStatus.SUCCESS, byId.get().getStatus());
        assertEquals("Объект Department", byId.get().getObject().get("name"));
        assertEquals("admin", byId.get().getActor());
        assertFalse(repository.findById(UUID.randomUUID()).isPresent());

        assertEquals(3, repository.findAll().size());
        assertEquals(2, repository.findByClassName("Department").size());
        assertEquals(2, repository.findByActor("admin").size());
        assertEquals(2, repository.findByStatus(HistoryStatus.FAULT).size());
        assertEquals(2, repository.findByObjectId(objectId).size());
        assertTrue(repository.findByClassName("Unknown").isEmpty());

        repository.clear();
        assertEquals(0, repository.count());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void historyServiceTracksSuccessfulAndFailedOperations() {
        HistoryService service = new HistoryService(repository, "junit-user");
        ItTeamFinderService business = new ItTeamFinderService(
                new ru.sfedu.itteamfinder.data.DataProviderRegistry(config,
                        ru.sfedu.itteamfinder.data.StorageType.MEMORY), service);

        Department created = business.createDepartment("Backend", "Серверная разработка").orElseThrow();
        business.updateDepartment(created.getId(), "Backend-2", "Обновлённое описание");
        assertThrows(RuntimeException.class, () -> business.createDepartment("", "Некорректные данные"));

        List<HistoryContent> all = repository.findAll();
        assertEquals(3, all.size());
        List<HistoryContent> byObject = repository.findByObjectId(created.getId());
        assertFalse(byObject.isEmpty());
        assertEquals("junit-user", byObject.get(0).getActor());
        assertTrue(byObject.stream().anyMatch(item -> item.getMethodName().equals("createDepartment")
                && item.getStatus() == HistoryStatus.SUCCESS));
        assertTrue(byObject.stream().anyMatch(item -> item.getMethodName().equals("updateDepartment")));

        List<HistoryContent> faults = repository.findByStatus(HistoryStatus.FAULT);
        assertEquals(1, faults.size());
        assertEquals("createDepartment", faults.get(0).getMethodName());
        assertEquals("junit-user", faults.get(0).getActor());
    }

    @Test
    void fallbackRepositorySwitchesToMemoryWhenMongoIsUnavailable() {
        HistoryRepository failing = new HistoryRepository() {
            @Override
            public void save(HistoryContent content) {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public Optional<HistoryContent> findById(UUID id) {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public List<HistoryContent> findAll() {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public List<HistoryContent> findByClassName(String className) {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public List<HistoryContent> findByActor(String actor) {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public List<HistoryContent> findByStatus(HistoryStatus status) {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public List<HistoryContent> findByObjectId(UUID objectId) {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public long count() {
                throw new HistoryException("MongoDB недоступна");
            }

            @Override
            public void clear() {
                throw new HistoryException("MongoDB недоступна");
            }
        };
        InMemoryHistoryRepository memory = new InMemoryHistoryRepository();
        try (FallbackHistoryRepository fallback = new FallbackHistoryRepository(failing, memory)) {
            HistoryContent item = content("Skill", "admin", HistoryStatus.SUCCESS, UUID.randomUUID());
            fallback.save(item);
            assertTrue(fallback.isFallbackActive());
            assertEquals(1, fallback.count());
            assertTrue(fallback.findById(item.getId()).isPresent());
            assertEquals(1, fallback.findAll().size());
            assertEquals(1, fallback.findByClassName("Skill").size());
            assertEquals(1, fallback.findByActor("admin").size());
            assertEquals(1, fallback.findByStatus(HistoryStatus.SUCCESS).size());
            assertEquals(1, fallback.findByObjectId((UUID) UUID.fromString(
                    String.valueOf(item.getObject().get("id")))).size());
            fallback.clear();
            assertEquals(0, fallback.count());
        }
    }
}
