package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.api.dto.CandidateMatch;
import ru.sfedu.itteamfinder.api.dto.EmployeeProfile;
import ru.sfedu.itteamfinder.api.dto.SkillLevelView;
import ru.sfedu.itteamfinder.exception.EntityNotFoundException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.ApplicationStatus;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.EmployeeSkill;
import ru.sfedu.itteamfinder.model.Project;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Позитивные и негативные тесты API для специалистов, их навыков,
 * поиска, сортировки, фильтрации и подбора кандидатов.
 */
class EmployeeClientTest extends TestBase {

    private static final class Scenario {
        Department backend;
        Department analytics;
        Skill java;
        Skill sql;
        Skill spring;
        Skill ml;
        Employee petrov;
        Employee smirnova;
        Employee kuznetsov;
        Employee novikova;
        Recruiter recruiter;
        Vacancy vacancy;
    }

    private Scenario scenario() {
        Scenario s = new Scenario();
        s.backend = department("Backend-разработка");
        s.analytics = department("Аналитика");
        s.java = skill("Java");
        s.sql = skill("SQL");
        s.spring = skill("Spring Boot");
        s.ml = skill("Машинное обучение");
        s.petrov = employee("Петров Алексей Иванович", "Backend-разработчик", 5, s.backend.getId());
        s.smirnova = employee("Смирнова Ольга Павловна", "Backend-разработчик", 3, s.backend.getId());
        s.kuznetsov = employee("Кузнецов Дмитрий Олегович", "Аналитик данных", 2, s.analytics.getId());
        s.novikova = employee("Новикова Анна Викторовна", "Backend-разработчик", 1, s.backend.getId());
        client.addEmployeeSkill(s.petrov.getId(), s.java.getId(), 5, 60);
        client.addEmployeeSkill(s.petrov.getId(), s.sql.getId(), 4, 48);
        client.addEmployeeSkill(s.petrov.getId(), s.spring.getId(), 4, 36);
        client.addEmployeeSkill(s.smirnova.getId(), s.java.getId(), 3, 30);
        client.addEmployeeSkill(s.smirnova.getId(), s.sql.getId(), 4, 36);
        client.addEmployeeSkill(s.kuznetsov.getId(), s.sql.getId(), 4, 24);
        client.addEmployeeSkill(s.kuznetsov.getId(), s.ml.getId(), 3, 18);
        client.addEmployeeSkill(s.novikova.getId(), s.java.getId(), 2, 12);
        s.recruiter = recruiter("Иванова Мария");
        s.vacancy = client.createVacancy("Backend-разработчик (Java)",
                "Разработка микросервисов", s.recruiter.getId()).orElseThrow();
        client.addVacancyRequirement(s.vacancy.getId(), s.java.getId(), 4);
        client.addVacancyRequirement(s.vacancy.getId(), s.sql.getId(), 3);
        client.addVacancyRequirement(s.vacancy.getId(), s.spring.getId(), 3);
        return s;
    }

    @Test
    void employeeCrudPositive() {
        Department backend = department("Backend");
        Department analytics = department("Аналитика");

        Employee created = client.createEmployee("  Петров Алексей ", " petrov@example.com ",
                " Backend-разработчик ", 5, backend.getId()).orElseThrow();
        assertEquals("Петров Алексей", created.getFullName());
        assertEquals("petrov@example.com", created.getEmail());
        assertEquals("Backend-разработчик", created.getPosition());
        assertEquals(5, created.getExperienceYears());
        assertEquals(backend.getId(), created.getDepartmentId());
        assertEquals(created, client.getEmployeeById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllEmployees().size());

        Employee updated = client.updateEmployee(created.getId(), "Петров Алексей Иванович",
                "petrov.new@example.com", "Ведущий разработчик", 6, analytics.getId()).orElseThrow();
        assertEquals("Петров Алексей Иванович", updated.getFullName());
        assertEquals("petrov.new@example.com", updated.getEmail());
        assertEquals("Ведущий разработчик", updated.getPosition());
        assertEquals(6, updated.getExperienceYears());
        assertEquals(analytics.getId(), updated.getDepartmentId());
        assertEquals(updated, client.getEmployeeById(created.getId()).orElseThrow());

        assertTrue(client.deleteEmployee(created.getId()));
        assertFalse(client.getEmployeeById(created.getId()).isPresent());
        assertTrue(client.getAllEmployees().isEmpty());
    }

    @Test
    void employeeNegativeScenarios() {
        Department backend = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, backend.getId());

        assertThrows(ValidationException.class, () -> client.createEmployee("", "a@example.com", "Dev", 1,
                backend.getId()));
        assertThrows(ValidationException.class, () -> client.createEmployee("Иванов", "bad", "Dev", 1,
                backend.getId()));
        assertThrows(ValidationException.class, () -> client.createEmployee("Иванов", "a@example.com", " ", 1,
                backend.getId()));
        assertThrows(ValidationException.class, () -> client.createEmployee("Иванов", "a@example.com", "Dev", -1,
                backend.getId()));
        assertThrows(ValidationException.class, () -> client.createEmployee("Иванов", "a@example.com", "Dev", 1,
                null));
        assertThrows(EntityNotFoundException.class, () -> client.createEmployee("Иванов", "a@example.com",
                "Dev", 1, UUID.randomUUID()));

        assertThrows(ValidationException.class, () -> client.getEmployeeById(null));
        assertFalse(client.getEmployeeById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.updateEmployee(employee.getId(), "", "a@example.com",
                "Dev", 2, backend.getId()));
        assertThrows(ValidationException.class, () -> client.updateEmployee(employee.getId(), "Петров",
                "bad-email", "Dev", 2, backend.getId()));
        assertThrows(ValidationException.class, () -> client.updateEmployee(employee.getId(), "Петров",
                "a@example.com", "Dev", -5, backend.getId()));
        assertThrows(EntityNotFoundException.class, () -> client.updateEmployee(employee.getId(), "Петров",
                "a@example.com", "Dev", 2, UUID.randomUUID()));
        assertThrows(EntityNotFoundException.class, () -> client.updateEmployee(UUID.randomUUID(), "Петров",
                "a@example.com", "Dev", 2, backend.getId()));
        assertThrows(EntityNotFoundException.class, () -> client.deleteEmployee(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.deleteEmployee(null));
    }

    @Test
    void deleteEmployeeCascadesDependentRecords() {
        Scenario s = scenario();
        client.addEmployeeSkill(s.novikova.getId(), s.sql.getId(), 2, 6);
        Application application = client.createApplication(s.vacancy.getId(), s.novikova.getId()).orElseThrow();
        Project project = client.createProject("Проект", "Описание", LocalDate.now(),
                LocalDate.now().plusMonths(2)).orElseThrow();
        Assignment assignment = client.assignEmployeeToProject(project.getId(), s.novikova.getId(), "Разработчик",
                LocalDate.now(), LocalDate.now().plusMonths(1)).orElseThrow();

        assertTrue(client.deleteEmployee(s.novikova.getId()));

        assertFalse(client.getEmployeeById(s.novikova.getId()).isPresent());
        assertTrue(client.getEmployeeSkillsByEmployee(s.petrov.getId()).size() > 0);
        assertTrue(client.getAllEmployeeSkills().stream()
                .noneMatch(link -> s.novikova.getId().equals(link.getEmployeeId())));
        assertFalse(client.getApplicationById(application.getId()).isPresent());
        assertFalse(client.getAssignmentById(assignment.getId()).isPresent());
        assertTrue(client.getVacancyById(s.vacancy.getId()).isPresent());
        assertTrue(client.getProjectById(project.getId()).isPresent());
    }

    @Test
    void viewSpecialistsAndProfile() {
        Scenario s = scenario();
        List<Employee> specialists = client.viewSpecialists();
        assertEquals(4, specialists.size());
        assertEquals("Кузнецов Дмитрий Олегович", specialists.get(0).getFullName());
        assertEquals("Новикова Анна Викторовна", specialists.get(1).getFullName());
        assertEquals("Петров Алексей Иванович", specialists.get(2).getFullName());
        assertEquals("Смирнова Ольга Павловна", specialists.get(3).getFullName());

        EmployeeProfile profile = client.viewSpecialistProfile(s.petrov.getId()).orElseThrow();
        assertEquals(s.petrov.getId(), profile.getEmployee().getId());
        assertEquals("Backend-разработка", profile.getDepartmentName());
        assertEquals(3, profile.getSkills().size());
        assertEquals("Java", profile.getSkills().get(0).getSkillName());
        assertEquals(5, profile.getSkills().get(0).getProficiencyLevel());
        assertEquals(60, profile.getSkills().get(0).getExperienceMonths());
        assertEquals("Spring Boot", profile.getSkills().get(1).getSkillName());
        assertEquals("SQL", profile.getSkills().get(2).getSkillName());
        assertFalse(profile.getSkills().isEmpty());
        assertFalse(profile.toString().isEmpty());

        assertFalse(client.viewSpecialistProfile(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.viewSpecialistProfile(null));

        EmployeeProfile emptySkillsProfile = client.viewSpecialistProfile(s.novikova.getId()).orElseThrow();
        assertEquals(1, emptySkillsProfile.getSkills().size());
    }

    @Test
    void sortSpecialistsByAllFields() {
        Scenario s = scenario();
        List<Employee> byNameAsc = client.sortSpecialists("fullName", true);
        assertEquals("Кузнецов Дмитрий Олегович", byNameAsc.get(0).getFullName());
        assertEquals("Смирнова Ольга Павловна", byNameAsc.get(3).getFullName());

        List<Employee> byNameDesc = client.sortSpecialists("fullName", false);
        assertEquals("Смирнова Ольга Павловна", byNameDesc.get(0).getFullName());

        List<Employee> byPosition = client.sortSpecialists("position", true);
        assertEquals("Backend-разработчик", byPosition.get(0).getPosition());
        assertEquals("Аналитик данных", byPosition.get(3).getPosition());

        List<Employee> byExperienceAsc = client.sortSpecialists("experienceYears", true);
        assertEquals(1, byExperienceAsc.get(0).getExperienceYears());
        assertEquals(5, byExperienceAsc.get(3).getExperienceYears());

        List<Employee> byExperienceDesc = client.sortSpecialists("EXPERIENCEYEARS", false);
        assertEquals(s.petrov.getId(), byExperienceDesc.get(0).getId());
        assertEquals(s.novikova.getId(), byExperienceDesc.get(3).getId());

        assertThrows(ValidationException.class, () -> client.sortSpecialists("unknown", true));
        assertThrows(ValidationException.class, () -> client.sortSpecialists(" ", true));
    }

    @Test
    void filterSpecialistsByPositionExperienceAndDepartment() {
        Scenario s = scenario();
        List<Employee> backendDevelopers = client.filterSpecialists("backend-разработчик", null, null);
        assertEquals(3, backendDevelopers.size());

        List<Employee> experienced = client.filterSpecialists(null, 3, null);
        assertEquals(2, experienced.size());
        assertTrue(experienced.stream().anyMatch(e -> e.getId().equals(s.petrov.getId())));
        assertTrue(experienced.stream().anyMatch(e -> e.getId().equals(s.smirnova.getId())));

        List<Employee> analytics = client.filterSpecialists(null, null, s.analytics.getId());
        assertEquals(1, analytics.size());
        assertEquals(s.kuznetsov.getId(), analytics.get(0).getId());

        List<Employee> combined = client.filterSpecialists("Backend-разработчик", 4, s.backend.getId());
        assertEquals(1, combined.size());
        assertEquals(s.petrov.getId(), combined.get(0).getId());

        assertTrue(client.filterSpecialists("Тестировщик", null, null).isEmpty());
        assertThrows(ValidationException.class, () -> client.filterSpecialists(null, -1, null));
    }

    @Test
    void searchSpecialistsByAllCriteria() {
        Scenario s = scenario();
        List<Employee> byNamePart = client.searchSpecialists("петров", null, null, null, null);
        assertEquals(1, byNamePart.size());
        assertEquals(s.petrov.getId(), byNamePart.get(0).getId());

        List<Employee> byPosition = client.searchSpecialists(null, "Backend-разработчик", null, null, null);
        assertEquals(3, byPosition.size());

        List<Employee> byExperience = client.searchSpecialists(null, null, 2, null, null);
        assertEquals(3, byExperience.size());

        List<Employee> javaAtLeast3 = client.searchSpecialists(null, null, null, s.java.getId(), 3);
        assertEquals(2, javaAtLeast3.size());
        assertTrue(javaAtLeast3.stream().anyMatch(e -> e.getId().equals(s.petrov.getId())));
        assertTrue(javaAtLeast3.stream().anyMatch(e -> e.getId().equals(s.smirnova.getId())));

        List<Employee> combined = client.searchSpecialists("Петров", "Backend-разработчик", 5, s.java.getId(), 5);
        assertEquals(1, combined.size());
        assertEquals(s.petrov.getId(), combined.get(0).getId());

        List<Employee> skillWithoutLevel = client.searchSpecialists(null, null, null, s.ml.getId(), null);
        assertEquals(1, skillWithoutLevel.size());
        assertEquals(s.kuznetsov.getId(), skillWithoutLevel.get(0).getId());

        assertTrue(client.searchSpecialists("Несуществующий", null, null, null, null).isEmpty());
        assertTrue(client.searchSpecialists(null, null, null, s.java.getId(), 5).size() == 1);
        assertThrows(ValidationException.class, () -> client.searchSpecialists(null, null, -1, null, null));
        assertThrows(ValidationException.class, () -> client.searchSpecialists(null, null, null, null, 3));
        assertThrows(ValidationException.class, () -> client.searchSpecialists(null, null, null, s.java.getId(), 0));
        assertThrows(ValidationException.class, () -> client.searchSpecialists(null, null, null, s.java.getId(), 6));
    }

    @Test
    void employeeSkillsCrudPositive() {
        Department backend = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, backend.getId());
        Skill java = skill("Java");
        Skill sql = skill("SQL");

        EmployeeSkill first = client.addEmployeeSkill(employee.getId(), java.getId(), 4, 36).orElseThrow();
        EmployeeSkill second = client.addEmployeeSkill(employee.getId(), sql.getId(), 3, 24).orElseThrow();
        assertEquals(first, client.getEmployeeSkillById(first.getId()).orElseThrow());
        assertEquals(2, client.getEmployeeSkillsByEmployee(employee.getId()).size());
        assertEquals(2, client.getAllEmployeeSkills().size());

        EmployeeSkill updated = client.updateEmployeeSkill(first.getId(), 5, 48).orElseThrow();
        assertEquals(5, updated.getProficiencyLevel());
        assertEquals(48, updated.getExperienceMonths());
        assertEquals(updated, client.getEmployeeSkillById(first.getId()).orElseThrow());

        assertTrue(client.deleteEmployeeSkill(second.getId()));
        assertFalse(client.getEmployeeSkillById(second.getId()).isPresent());
        assertEquals(1, client.getEmployeeSkillsByEmployee(employee.getId()).size());
    }

    @Test
    void employeeSkillsNegativeScenarios() {
        Department backend = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, backend.getId());
        Skill java = skill("Java");
        EmployeeSkill link = client.addEmployeeSkill(employee.getId(), java.getId(), 4, 36).orElseThrow();

        assertThrows(ValidationException.class, () -> client.addEmployeeSkill(null, java.getId(), 3, 10));
        assertThrows(ValidationException.class, () -> client.addEmployeeSkill(employee.getId(), null, 3, 10));
        assertThrows(ValidationException.class, () -> client.addEmployeeSkill(employee.getId(), java.getId(), 0, 10));
        assertThrows(ValidationException.class, () -> client.addEmployeeSkill(employee.getId(), java.getId(), 6, 10));
        assertThrows(ValidationException.class, () -> client.addEmployeeSkill(employee.getId(), java.getId(), 3, -1));
        assertThrows(ValidationException.class, () -> client.addEmployeeSkill(employee.getId(), java.getId(), 3, 10));
        assertThrows(EntityNotFoundException.class, () -> client.addEmployeeSkill(UUID.randomUUID(), java.getId(),
                3, 10));
        assertThrows(EntityNotFoundException.class, () -> client.addEmployeeSkill(employee.getId(),
                UUID.randomUUID(), 3, 10));

        assertThrows(ValidationException.class, () -> client.getEmployeeSkillById(null));
        assertFalse(client.getEmployeeSkillById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.getEmployeeSkillsByEmployee(null));
        assertThrows(EntityNotFoundException.class, () -> client.getEmployeeSkillsByEmployee(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.updateEmployeeSkill(link.getId(), 6, 10));
        assertThrows(ValidationException.class, () -> client.updateEmployeeSkill(link.getId(), 3, -2));
        assertThrows(EntityNotFoundException.class, () -> client.updateEmployeeSkill(UUID.randomUUID(), 3, 10));
        assertThrows(ValidationException.class, () -> client.deleteEmployeeSkill(null));
        assertThrows(EntityNotFoundException.class, () -> client.deleteEmployeeSkill(UUID.randomUUID()));
    }

    @Test
    void searchByVacancyRequirementsPositiveAndNegative() {
        Scenario s = scenario();
        List<Employee> matching = client.searchByVacancyRequirements(s.vacancy.getId());
        assertEquals(1, matching.size());
        assertEquals(s.petrov.getId(), matching.get(0).getId());

        Vacancy emptyVacancy = client.createVacancy("Без требований", "Описание", s.recruiter.getId()).orElseThrow();
        assertTrue(client.searchByVacancyRequirements(emptyVacancy.getId()).isEmpty());

        assertThrows(ValidationException.class, () -> client.searchByVacancyRequirements(null));
        assertThrows(EntityNotFoundException.class,
                () -> client.searchByVacancyRequirements(UUID.randomUUID()));
    }

    @Test
    void selectCandidatesProducesExplainableScores() {
        Scenario s = scenario();
        Employee noSkills = employee("Без навыков", "Стажёр", 0, s.backend.getId());
        List<CandidateMatch> matches = client.selectCandidates(s.vacancy.getId());

        assertEquals(4, matches.size());
        assertEquals(s.petrov.getId(), matches.get(0).getEmployee().getId());
        assertEquals(100.0, matches.get(0).getScore(), 0.001);
        assertEquals(3, matches.get(0).getMatchedRequirements());
        assertEquals(3, matches.get(0).getTotalRequirements());

        assertEquals(s.smirnova.getId(), matches.get(1).getEmployee().getId());
        assertEquals(58.33, matches.get(1).getScore(), 0.01);
        assertEquals(1, matches.get(1).getMatchedRequirements());

        assertEquals(s.kuznetsov.getId(), matches.get(2).getEmployee().getId());
        assertEquals(33.33, matches.get(2).getScore(), 0.01);
        assertEquals(1, matches.get(2).getMatchedRequirements());

        assertEquals(s.novikova.getId(), matches.get(3).getEmployee().getId());
        assertEquals(16.67, matches.get(3).getScore(), 0.01);
        assertEquals(0, matches.get(3).getMatchedRequirements());

        assertTrue(matches.stream().noneMatch(m -> m.getEmployee().getId().equals(noSkills.getId())),
                "Специалист без совпадений не должен попадать в выдачу");
        for (int i = 1; i < matches.size(); i++) {
            assertTrue(matches.get(i - 1).getScore() >= matches.get(i).getScore(),
                    "Кандидаты должны быть отсортированы по убыванию оценки");
        }
        assertTrue(matches.get(0).getDetails().stream().anyMatch(d -> d.contains("Навык Java")
                && d.contains("выполнено")));
        assertTrue(matches.get(1).getDetails().stream().anyMatch(d -> d.contains("частично (3/4)")));
        assertTrue(matches.get(2).getDetails().stream().anyMatch(d -> d.contains("отсутствует")));
        assertFalse(matches.get(0).toString().isEmpty());
    }

    @Test
    void selectCandidatesReturnsEmptyForVacancyWithoutRequirementsAndThrowsForInvalidInput() {
        Scenario s = scenario();
        Vacancy emptyVacancy = client.createVacancy("Без требований", "Описание", s.recruiter.getId()).orElseThrow();
        assertTrue(client.selectCandidates(emptyVacancy.getId()).isEmpty());
        assertThrows(ValidationException.class, () -> client.selectCandidates(null));
        assertThrows(EntityNotFoundException.class, () -> client.selectCandidates(UUID.randomUUID()));
    }
}
