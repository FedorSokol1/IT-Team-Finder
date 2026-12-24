package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.exception.EntityNotFoundException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;
import ru.sfedu.itteamfinder.model.VacancySkill;
import ru.sfedu.itteamfinder.model.VacancyStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Позитивные и негативные тесты API для вакансий и требований к вакансиям.
 */
class VacancyClientTest extends TestBase {

    @Test
    void vacancyCrudAndClosingPositive() {
        Recruiter recruiter = recruiter("Иванова Мария");
        Vacancy created = client.createVacancy("  Backend-разработчик ", " Разработка сервисов ",
                recruiter.getId()).orElseThrow();
        assertEquals("Backend-разработчик", created.getTitle());
        assertEquals("Разработка сервисов", created.getDescription());
        assertEquals(VacancyStatus.OPEN, created.getStatus());
        assertEquals(recruiter.getId(), created.getRecruiterId());
        assertEquals(LocalDate.now(), created.getCreatedAt());
        assertEquals(created, client.getVacancyById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllVacancies().size());

        Vacancy updated = client.updateVacancy(created.getId(), "Senior Backend-разработчик",
                "Обновлённое описание").orElseThrow();
        assertEquals("Senior Backend-разработчик", updated.getTitle());
        assertEquals("Обновлённое описание", updated.getDescription());
        assertEquals(VacancyStatus.OPEN, updated.getStatus());

        Vacancy closed = client.closeVacancy(created.getId()).orElseThrow();
        assertEquals(VacancyStatus.CLOSED, closed.getStatus());
        assertEquals(VacancyStatus.CLOSED, client.getVacancyById(created.getId()).orElseThrow().getStatus());

        assertTrue(client.deleteVacancy(created.getId()));
        assertFalse(client.getVacancyById(created.getId()).isPresent());
        assertTrue(client.getAllVacancies().isEmpty());
    }

    @Test
    void vacanciesAreSortedByTitle() {
        Recruiter recruiter = recruiter("Иванова Мария");
        client.createVacancy("Яванский разработчик", "Описание", recruiter.getId());
        client.createVacancy("Аналитик данных", "Описание", recruiter.getId());
        client.createVacancy("Backend-разработчик", "Описание", recruiter.getId());
        List<Vacancy> vacancies = client.getAllVacancies();
        assertEquals("Backend-разработчик", vacancies.get(0).getTitle());
        assertEquals("Аналитик данных", vacancies.get(1).getTitle());
        assertEquals("Яванский разработчик", vacancies.get(2).getTitle());
    }

    @Test
    void vacancyNegativeScenarios() {
        Recruiter recruiter = recruiter("Иванова Мария");
        Vacancy vacancy = client.createVacancy("Backend", "Описание", recruiter.getId()).orElseThrow();

        assertThrows(ValidationException.class, () -> client.createVacancy("", "Описание", recruiter.getId()));
        assertThrows(ValidationException.class, () -> client.createVacancy("Backend", " ", recruiter.getId()));
        assertThrows(ValidationException.class, () -> client.createVacancy("Backend", "Описание", null));
        assertThrows(EntityNotFoundException.class,
                () -> client.createVacancy("Backend", "Описание", UUID.randomUUID()));

        assertThrows(ValidationException.class, () -> client.getVacancyById(null));
        assertFalse(client.getVacancyById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.updateVacancy(vacancy.getId(), "", "Описание"));
        assertThrows(ValidationException.class, () -> client.updateVacancy(vacancy.getId(), "Backend", ""));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateVacancy(UUID.randomUUID(), "Backend", "Описание"));
        assertThrows(EntityNotFoundException.class, () -> client.closeVacancy(UUID.randomUUID()));
        assertThrows(EntityNotFoundException.class, () -> client.deleteVacancy(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.deleteVacancy(null));

        client.closeVacancy(vacancy.getId());
        assertThrows(ValidationException.class, () -> client.closeVacancy(vacancy.getId()));
        assertThrows(ValidationException.class, () -> client.updateVacancy(vacancy.getId(), "Новое", "Описание"));
        assertEquals(VacancyStatus.CLOSED, client.getVacancyById(vacancy.getId()).orElseThrow().getStatus());
    }

    @Test
    void vacancyRequirementsCrudPositive() {
        Recruiter recruiter = recruiter("Иванова Мария");
        Vacancy vacancy = client.createVacancy("Backend", "Описание", recruiter.getId()).orElseThrow();
        Skill java = skill("Java");
        Skill sql = skill("SQL");

        VacancySkill first = client.addVacancyRequirement(vacancy.getId(), java.getId(), 4).orElseThrow();
        VacancySkill second = client.addVacancyRequirement(vacancy.getId(), sql.getId(), 3).orElseThrow();
        assertEquals(first, client.getVacancyRequirementById(first.getId()).orElseThrow());
        assertEquals(2, client.getVacancyRequirements(vacancy.getId()).size());
        assertEquals(2, client.getAllVacancyRequirements().size());

        VacancySkill updated = client.updateVacancyRequirement(first.getId(), 5).orElseThrow();
        assertEquals(5, updated.getRequiredLevel());
        assertEquals(updated, client.getVacancyRequirementById(first.getId()).orElseThrow());

        assertTrue(client.deleteVacancyRequirement(second.getId()));
        assertFalse(client.getVacancyRequirementById(second.getId()).isPresent());
        assertEquals(1, client.getVacancyRequirements(vacancy.getId()).size());
    }

    @Test
    void vacancyRequirementsNegativeScenarios() {
        Recruiter recruiter = recruiter("Иванова Мария");
        Vacancy vacancy = client.createVacancy("Backend", "Описание", recruiter.getId()).orElseThrow();
        Skill java = skill("Java");
        Skill sql = skill("SQL");
        VacancySkill requirement = client.addVacancyRequirement(vacancy.getId(), java.getId(), 4).orElseThrow();

        assertThrows(ValidationException.class, () -> client.addVacancyRequirement(null, java.getId(), 4));
        assertThrows(ValidationException.class, () -> client.addVacancyRequirement(vacancy.getId(), null, 4));
        assertThrows(ValidationException.class, () -> client.addVacancyRequirement(vacancy.getId(), sql.getId(), 0));
        assertThrows(ValidationException.class, () -> client.addVacancyRequirement(vacancy.getId(), sql.getId(), 6));
        assertThrows(ValidationException.class, () -> client.addVacancyRequirement(vacancy.getId(), java.getId(), 3));
        assertThrows(EntityNotFoundException.class,
                () -> client.addVacancyRequirement(UUID.randomUUID(), sql.getId(), 3));
        assertThrows(EntityNotFoundException.class,
                () -> client.addVacancyRequirement(vacancy.getId(), UUID.randomUUID(), 3));

        assertThrows(ValidationException.class, () -> client.getVacancyRequirementById(null));
        assertFalse(client.getVacancyRequirementById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.getVacancyRequirements(null));
        assertThrows(EntityNotFoundException.class, () -> client.getVacancyRequirements(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.updateVacancyRequirement(requirement.getId(), 6));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateVacancyRequirement(UUID.randomUUID(), 3));
        assertThrows(EntityNotFoundException.class,
                () -> client.deleteVacancyRequirement(UUID.randomUUID()));

        client.closeVacancy(vacancy.getId());
        assertThrows(ValidationException.class,
                () -> client.addVacancyRequirement(vacancy.getId(), sql.getId(), 3));
        assertThrows(ValidationException.class, () -> client.updateVacancyRequirement(requirement.getId(), 5));
        assertThrows(ValidationException.class, () -> client.deleteVacancyRequirement(requirement.getId()));
    }

    @Test
    void deleteVacancyCascadesRequirementsAndApplications() {
        Recruiter recruiter = recruiter("Иванова Мария");
        Vacancy vacancy = client.createVacancy("Backend", "Описание", recruiter.getId()).orElseThrow();
        Skill java = skill("Java");
        VacancySkill requirement = client.addVacancyRequirement(vacancy.getId(), java.getId(), 4).orElseThrow();
        Department department = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, department.getId());
        Application application = client.createApplication(vacancy.getId(), employee.getId()).orElseThrow();

        assertTrue(client.deleteVacancy(vacancy.getId()));

        assertFalse(client.getVacancyById(vacancy.getId()).isPresent());
        assertFalse(client.getVacancyRequirementById(requirement.getId()).isPresent());
        assertFalse(client.getApplicationById(application.getId()).isPresent());
        assertTrue(client.getEmployeeById(employee.getId()).isPresent());
    }
}
