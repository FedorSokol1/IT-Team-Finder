package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.history.InMemoryHistoryRepository;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Базовый класс модульных тестов. Инициализирует временный каталог,
 * тестовую конфигурацию и клиент библиотеки с хранилищем в памяти.
 * Все тестовые классы наследуются от данного класса (требование TestBase).
 */
public abstract class TestBase {

    @TempDir
    protected Path tempDir;

    protected AppConfig config;
    protected InMemoryHistoryRepository historyRepository;
    protected ItTeamFinderClient client;

    @BeforeEach
    void initBase() {
        config = createTestConfig("memory");
        historyRepository = new InMemoryHistoryRepository();
        client = new ItTeamFinderClient(config, StorageType.MEMORY, historyRepository);
    }

    @AfterEach
    void tearDownBase() {
        if (client != null) {
            client.close();
        }
    }

    /**
     * Формирует тестовую конфигурацию с временными каталогами и отдельной БД HSQLDB.
     *
     * @param storageType тип хранилища
     * @return конфигурация
     */
    protected AppConfig createTestConfig(String storageType) {
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put(Constants.STORAGE_TYPE, storageType);
        properties.put(Constants.STORAGE_CSV_DIR, tempDir.resolve("csv").toString());
        properties.put(Constants.STORAGE_XML_DIR, tempDir.resolve("xml").toString());
        properties.put(Constants.DB_PLATFORM, "hsqldb");
        properties.put(Constants.DB_URL, "jdbc:hsqldb:mem:itteamfinder_test_" + UUID.randomUUID().toString().replace("-", ""));
        properties.put(Constants.DB_USER, "SA");
        properties.put(Constants.DB_PASSWORD, "");
        properties.put(Constants.HISTORY_TYPE, "memory");
        properties.put(Constants.MONGO_URI, "mongodb://localhost:27017");
        properties.put(Constants.MONGO_DATABASE, "itteamfinder_test");
        properties.put(Constants.MONGO_COLLECTION, "history_test");
        properties.put(Constants.DEMO_PLANETS, "Земля,Сатурн,Марс,Венера");
        return new AppConfig(properties);
    }

    protected ItTeamFinderClient createClient(StorageType storageType) {
        return new ItTeamFinderClient(config, storageType, new InMemoryHistoryRepository());
    }

    protected Department department(String name) {
        return client.createDepartment(name, "Описание подразделения " + name).orElseThrow();
    }

    protected Recruiter recruiter(String name) {
        return client.createRecruiter(name, "recruiter" + Math.abs(name.hashCode()) + "@example.com",
                "IT-рекрутинг").orElseThrow();
    }

    protected Skill skill(String name) {
        return client.createSkill(name, "Категория " + name).orElseThrow();
    }

    protected Employee employee(String name, String position, int experience, UUID departmentId) {
        return client.createEmployee(name, "user" + Math.abs(name.hashCode()) + "@example.com",
                position, experience, departmentId).orElseThrow();
    }

    protected LocalDate today() {
        return LocalDate.now();
    }
}
