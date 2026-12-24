package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.sfedu.itteamfinder.api.dto.CandidateMatch;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.history.InMemoryHistoryRepository;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.ApplicationStatus;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.Project;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционные тесты полного сценария подбора специалистов и формирования
 * проектной команды для всех типов хранилищ: CSV, XML, JDBC (HSQLDB) и memory.
 */
class StorageIntegrationTest extends TestBase {

    private void runScenario(ItTeamFinderClient api) {
        Department backend = api.createDepartment("Backend-разработка", "Серверная разработка").orElseThrow();
        Recruiter recruiter = api.createRecruiter("Иванова Мария", "maria@example.com", "IT-рекрутинг")
                .orElseThrow();
        Skill java = api.createSkill("Java", "Языки программирования").orElseThrow();
        Skill sql = api.createSkill("SQL", "Базы данных").orElseThrow();
        Employee petrov = api.createEmployee("Петров Алексей", "petrov@example.com",
                "Backend-разработчик", 5, backend.getId()).orElseThrow();
        Employee smirnova = api.createEmployee("Смирнова Ольга", "smirnova@example.com",
                "Backend-разработчик", 3, backend.getId()).orElseThrow();
        api.addEmployeeSkill(petrov.getId(), java.getId(), 5, 60).orElseThrow();
        api.addEmployeeSkill(petrov.getId(), sql.getId(), 4, 48).orElseThrow();
        api.addEmployeeSkill(smirnova.getId(), java.getId(), 3, 24).orElseThrow();

        Vacancy vacancy = api.createVacancy("Backend-разработчик (Java)", "Микросервисы на Java",
                recruiter.getId()).orElseThrow();
        api.addVacancyRequirement(vacancy.getId(), java.getId(), 4).orElseThrow();
        api.addVacancyRequirement(vacancy.getId(), sql.getId(), 3).orElseThrow();

        List<Employee> found = api.searchSpecialists("Петров", null, 5, java.getId(), 5);
        assertEquals(1, found.size());
        List<CandidateMatch> candidates = api.selectCandidates(vacancy.getId());
        assertEquals(2, candidates.size());
        assertEquals(petrov.getId(), candidates.get(0).getEmployee().getId());
        assertEquals(100.0, candidates.get(0).getScore(), 0.001);
        assertEquals(smirnova.getId(), candidates.get(1).getEmployee().getId());
        assertTrue(candidates.get(1).getScore() > 0.0 && candidates.get(1).getScore() < 100.0);

        Application application = api.createApplication(vacancy.getId(), petrov.getId()).orElseThrow();
        api.updateApplicationStatus(application.getId(), ApplicationStatus.IN_REVIEW);
        api.updateApplicationStatus(application.getId(), ApplicationStatus.ACCEPTED);
        assertEquals(1, api.viewApplicationsByStatus(ApplicationStatus.ACCEPTED).size());

        LocalDate start = LocalDate.now();
        LocalDate end = start.plusMonths(2);
        Project project = api.createProject("Портал подбора команд", "Веб-портал", start, end).orElseThrow();
        Assignment assignment = api.assignEmployeeToProject(project.getId(), petrov.getId(), "Техлид",
                start, end).orElseThrow();
        assertEquals(1, api.getAssignmentsByProject(project.getId()).size());
        assertEquals(assignment.getId(), api.getAssignmentsByEmployee(petrov.getId()).get(0).getId());

        // Проверяем обновление и каскадное удаление на выбранном хранилище.
        api.updateVacancy(vacancy.getId(), "Senior Backend-разработчик", "Обновлённое описание");
        api.closeVacancy(vacancy.getId());
        assertTrue(api.deleteVacancy(vacancy.getId()));
        assertFalse(api.getApplicationById(application.getId()).isPresent());
        assertTrue(api.getEmployeeById(petrov.getId()).isPresent());
        assertTrue(api.deleteProject(project.getId()));
        assertFalse(api.getAssignmentById(assignment.getId()).isPresent());
    }

    @ParameterizedTest
    @EnumSource(StorageType.class)
    void fullScenarioWorksForEveryStorageType(StorageType storageType) {
        try (ItTeamFinderClient api = new ItTeamFinderClient(config, storageType, new InMemoryHistoryRepository())) {
            runScenario(api);
        }
    }

    @Test
    void clientConstructorWithConfigUsesHistoryTypeParameter() {
        try (ItTeamFinderClient api = new ItTeamFinderClient(config)) {
            assertEquals(StorageType.MEMORY, api.getStorageType());
            assertEquals(InMemoryHistoryRepository.class, api.getHistoryService().getRepository().getClass());
            Department department = api.createDepartment("Backend", "Описание").orElseThrow();
            assertEquals(1, api.getAllHistory().size());
            assertTrue(api.getAllHistory().get(0).getObject().containsKey("name"));
            assertEquals(department.getId(), api.getAllDepartments().get(0).getId());
        }
    }

    @Test
    void csvAndXmlRepositoriesProduceSameDomainResults() {
        ItTeamFinderClient csvClient = createClient(StorageType.CSV);
        ItTeamFinderClient xmlClient = createClient(StorageType.XML);
        try {
            for (ItTeamFinderClient api : new ItTeamFinderClient[]{csvClient, xmlClient}) {
                Department department = api.createDepartment("Backend", "Описание").orElseThrow();
                api.createEmployee("Петров Алексей", "petrov@example.com", "Backend-разработчик",
                        5, department.getId());
            }
            assertEquals(csvClient.getAllEmployees().size(), xmlClient.getAllEmployees().size());
            assertEquals(1, csvClient.getAllEmployees().size());
            assertEquals(1, xmlClient.getAllEmployees().size());
            assertEquals("Петров Алексей", csvClient.getAllEmployees().get(0).getFullName());
            assertEquals("Петров Алексей", xmlClient.getAllEmployees().get(0).getFullName());
            assertEquals("Backend", csvClient.getAllDepartments().get(0).getName());
            assertEquals("Backend", xmlClient.getAllDepartments().get(0).getName());
        } finally {
            csvClient.close();
            xmlClient.close();
        }
    }
}
