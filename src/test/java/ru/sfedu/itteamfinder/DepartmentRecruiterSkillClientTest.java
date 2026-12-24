package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.exception.EntityNotFoundException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Позитивные и негативные тесты API для подразделений, рекрутеров и навыков.
 */
class DepartmentRecruiterSkillClientTest extends TestBase {

    @Test
    void departmentCrudPositive() {
        Department created = client.createDepartment("  Backend  ", "  Серверная разработка  ").orElseThrow();
        assertNotNull(created.getId());
        assertEquals("Backend", created.getName());
        assertEquals("Серверная разработка", created.getDescription());

        assertEquals(created, client.getDepartmentById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllDepartments().size());

        Department updated = client.updateDepartment(created.getId(), "Platform", "Платформа").orElseThrow();
        assertEquals("Platform", updated.getName());
        assertEquals(updated, client.getDepartmentById(created.getId()).orElseThrow());

        assertTrue(client.deleteDepartment(created.getId()));
        assertFalse(client.getDepartmentById(created.getId()).isPresent());
        assertTrue(client.getAllDepartments().isEmpty());
    }

    @Test
    void departmentsAreSortedByName() {
        client.createDepartment("Ядро", "Описание");
        client.createDepartment("Аналитика", "Описание");
        client.createDepartment("Backend", "Описание");
        List<Department> departments = client.getAllDepartments();
        assertEquals(Arrays.asList("Backend", "Аналитика", "Ядро"),
                Arrays.asList(departments.get(0).getName(), departments.get(1).getName(),
                        departments.get(2).getName()));
    }

    @Test
    void departmentNegativeScenarios() {
        assertThrows(ValidationException.class, () -> client.createDepartment("   ", "Описание"));
        assertThrows(ValidationException.class, () -> client.createDepartment(null, "Описание"));
        assertThrows(ValidationException.class, () -> client.createDepartment("Backend", " "));
        assertThrows(ValidationException.class, () -> client.getDepartmentById(null));
        assertFalse(client.getDepartmentById(UUID.randomUUID()).isPresent());

        Department created = department("Backend");
        assertThrows(ValidationException.class, () -> client.updateDepartment(created.getId(), "", "Описание"));
        assertThrows(ValidationException.class, () -> client.updateDepartment(created.getId(), "Backend", ""));
        assertThrows(ValidationException.class, () -> client.updateDepartment(null, "Backend", "Описание"));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateDepartment(UUID.randomUUID(), "Backend", "Описание"));
        assertThrows(EntityNotFoundException.class, () -> client.deleteDepartment(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.deleteDepartment(null));

        employee("Петров", "Backend-разработчик", 3, created.getId());
        assertThrows(ValidationException.class, () -> client.deleteDepartment(created.getId()));
        assertTrue(client.getDepartmentById(created.getId()).isPresent());
    }

    @Test
    void recruiterCrudPositive() {
        Recruiter created = client.createRecruiter("  Иванова Мария ", " maria@example.com ", " IT-рекрутинг ")
                .orElseThrow();
        assertEquals("Иванова Мария", created.getFullName());
        assertEquals("maria@example.com", created.getEmail());
        assertEquals("IT-рекрутинг", created.getSpecialization());
        assertEquals(created, client.getRecruiterById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllRecruiters().size());

        Recruiter updated = client.updateRecruiter(created.getId(), "Иванова Мария Сергеевна",
                "maria.new@example.com", "Технический рекрутинг").orElseThrow();
        assertEquals("Иванова Мария Сергеевна", updated.getFullName());
        assertEquals("maria.new@example.com", updated.getEmail());
        assertEquals(updated, client.getRecruiterById(created.getId()).orElseThrow());

        assertTrue(client.deleteRecruiter(created.getId()));
        assertFalse(client.getRecruiterById(created.getId()).isPresent());
        assertTrue(client.getAllRecruiters().isEmpty());
    }

    @Test
    void recruiterNegativeScenarios() {
        assertThrows(ValidationException.class, () -> client.createRecruiter("", "a@example.com", "IT"));
        assertThrows(ValidationException.class, () -> client.createRecruiter("Иванов", "bad-email", "IT"));
        assertThrows(ValidationException.class, () -> client.createRecruiter("Иванов", "a@example.com", " "));
        assertThrows(ValidationException.class, () -> client.getRecruiterById(null));
        assertFalse(client.getRecruiterById(UUID.randomUUID()).isPresent());

        Recruiter created = recruiter("Иванова");
        assertThrows(ValidationException.class,
                () -> client.updateRecruiter(created.getId(), "Иванова", "invalid", "IT"));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateRecruiter(UUID.randomUUID(), "Иванова", "a@example.com", "IT"));
        assertThrows(EntityNotFoundException.class, () -> client.deleteRecruiter(UUID.randomUUID()));

        client.createVacancy("Backend-разработчик", "Описание вакансии", created.getId());
        assertThrows(ValidationException.class, () -> client.deleteRecruiter(created.getId()));
        assertTrue(client.getRecruiterById(created.getId()).isPresent());
    }

    @Test
    void skillCrudPositive() {
        Skill created = client.createSkill("  Java ", " Языки программирования ").orElseThrow();
        assertEquals("Java", created.getName());
        assertEquals("Языки программирования", created.getCategory());
        assertEquals(created, client.getSkillById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllSkills().size());

        Skill updated = client.updateSkill(created.getId(), "Java 17", "Backend").orElseThrow();
        assertEquals("Java 17", updated.getName());
        assertEquals("Backend", updated.getCategory());
        assertEquals(updated, client.getSkillById(created.getId()).orElseThrow());

        assertTrue(client.deleteSkill(created.getId()));
        assertFalse(client.getSkillById(created.getId()).isPresent());
        assertTrue(client.getAllSkills().isEmpty());
    }

    @Test
    void skillNegativeScenarios() {
        assertThrows(ValidationException.class, () -> client.createSkill("", "Категория"));
        assertThrows(ValidationException.class, () -> client.createSkill("Java", " "));
        assertThrows(ValidationException.class, () -> client.getSkillById(null));
        assertFalse(client.getSkillById(UUID.randomUUID()).isPresent());

        Skill java = skill("Java");
        Skill sql = skill("SQL");
        assertThrows(ValidationException.class, () -> client.createSkill("java", "Дубликат"));
        assertThrows(ValidationException.class, () -> client.updateSkill(sql.getId(), "JAVA", "Категория"));
        assertThrows(EntityNotFoundException.class, () -> client.updateSkill(UUID.randomUUID(), "Go", "Язык"));
        assertThrows(EntityNotFoundException.class, () -> client.deleteSkill(UUID.randomUUID()));

        Department department = department("Backend");
        ru.sfedu.itteamfinder.model.Employee employee = employee("Петров", "Разработчик", 2, department.getId());
        client.addEmployeeSkill(employee.getId(), java.getId(), 4, 24);
        assertThrows(ValidationException.class, () -> client.deleteSkill(java.getId()));

        Recruiter recruiter = recruiter("Иванова");
        Vacancy vacancy = client.createVacancy("Backend", "Описание", recruiter.getId()).orElseThrow();
        client.addVacancyRequirement(vacancy.getId(), sql.getId(), 3);
        assertThrows(ValidationException.class, () -> client.deleteSkill(sql.getId()));
        assertTrue(client.getSkillById(java.getId()).isPresent());
        assertTrue(client.getSkillById(sql.getId()).isPresent());
    }
}
