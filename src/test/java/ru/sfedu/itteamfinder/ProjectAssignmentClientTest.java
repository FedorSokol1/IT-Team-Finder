package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.exception.EntityNotFoundException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.Project;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Позитивные и негативные тесты API для проектов и назначений сотрудников.
 */
class ProjectAssignmentClientTest extends TestBase {

    private LocalDate start() {
        return LocalDate.now();
    }

    private LocalDate end() {
        return LocalDate.now().plusMonths(3);
    }

    @Test
    void projectCrudPositive() {
        Project created = client.createProject("  Портал подбора команд ", " Описание проекта ",
                start(), end()).orElseThrow();
        assertEquals("Портал подбора команд", created.getName());
        assertEquals("Описание проекта", created.getDescription());
        assertEquals(start(), created.getStartDate());
        assertEquals(end(), created.getEndDate());
        assertEquals(created, client.getProjectById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllProjects().size());

        Project updated = client.updateProject(created.getId(), "Портал подбора IT-команд",
                "Обновлённое описание", start().plusDays(1), end().plusDays(5)).orElseThrow();
        assertEquals("Портал подбора IT-команд", updated.getName());
        assertEquals("Обновлённое описание", updated.getDescription());
        assertEquals(start().plusDays(1), updated.getStartDate());
        assertEquals(end().plusDays(5), updated.getEndDate());
        assertEquals(updated, client.getProjectById(created.getId()).orElseThrow());

        assertTrue(client.deleteProject(created.getId()));
        assertFalse(client.getProjectById(created.getId()).isPresent());
        assertTrue(client.getAllProjects().isEmpty());
    }

    @Test
    void projectsAreSortedByName() {
        client.createProject("Ядро", "Описание", start(), end());
        client.createProject("Аналитика", "Описание", start(), end());
        client.createProject("Backend", "Описание", start(), end());
        List<Project> projects = client.getAllProjects();
        assertEquals("Backend", projects.get(0).getName());
        assertEquals("Аналитика", projects.get(1).getName());
        assertEquals("Ядро", projects.get(2).getName());
    }

    @Test
    void projectNegativeScenarios() {
        Project project = client.createProject("Проект", "Описание", start(), end()).orElseThrow();

        assertThrows(ValidationException.class, () -> client.createProject("", "Описание", start(), end()));
        assertThrows(ValidationException.class, () -> client.createProject("Проект", " ", start(), end()));
        assertThrows(ValidationException.class, () -> client.createProject("Проект", "Описание", null, end()));
        assertThrows(ValidationException.class, () -> client.createProject("Проект", "Описание", start(), null));
        assertThrows(ValidationException.class,
                () -> client.createProject("Проект", "Описание", end(), start()));

        assertThrows(ValidationException.class, () -> client.getProjectById(null));
        assertFalse(client.getProjectById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class,
                () -> client.updateProject(project.getId(), "", "Описание", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.updateProject(project.getId(), "Проект", " ", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.updateProject(project.getId(), "Проект", "Описание", end(), start()));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateProject(UUID.randomUUID(), "Проект", "Описание", start(), end()));
        assertThrows(EntityNotFoundException.class, () -> client.deleteProject(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.deleteProject(null));
    }

    @Test
    void updateProjectRejectsShrinkingBelowAssignments() {
        Department department = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, department.getId());
        Project project = client.createProject("Проект", "Описание", start(), end()).orElseThrow();
        client.assignEmployeeToProject(project.getId(), employee.getId(), "Разработчик", start(), end());

        assertThrows(ValidationException.class,
                () -> client.updateProject(project.getId(), "Проект", "Описание", start().plusDays(1), end()));
        assertThrows(ValidationException.class,
                () -> client.updateProject(project.getId(), "Проект", "Описание", start(), end().minusDays(1)));
        assertTrue(client.updateProject(project.getId(), "Проект", "Описание", start(), end().plusDays(1)).isPresent());
    }

    @Test
    void assignmentCrudPositive() {
        Department department = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, department.getId());
        Project project = client.createProject("Проект", "Описание", start(), end()).orElseThrow();

        Assignment created = client.assignEmployeeToProject(project.getId(), employee.getId(),
                "  Техлид ", start(), end().minusMonths(1)).orElseThrow();
        assertEquals(project.getId(), created.getProjectId());
        assertEquals(employee.getId(), created.getEmployeeId());
        assertEquals("Техлид", created.getRole());
        assertEquals(start(), created.getStartDate());
        assertEquals(end().minusMonths(1), created.getEndDate());
        assertEquals(created, client.getAssignmentById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllAssignments().size());
        assertEquals(1, client.getAssignmentsByProject(project.getId()).size());
        assertEquals(1, client.getAssignmentsByEmployee(employee.getId()).size());

        Assignment updated = client.updateAssignment(created.getId(), "Архитектор",
                start().plusDays(1), end()).orElseThrow();
        assertEquals("Архитектор", updated.getRole());
        assertEquals(start().plusDays(1), updated.getStartDate());
        assertEquals(end(), updated.getEndDate());
        assertEquals(updated, client.getAssignmentById(created.getId()).orElseThrow());

        assertTrue(client.deleteAssignment(created.getId()));
        assertFalse(client.getAssignmentById(created.getId()).isPresent());
        assertTrue(client.getAssignmentsByProject(project.getId()).isEmpty());
    }

    @Test
    void assignmentsByProjectAreSortedByRole() {
        Department department = department("Backend");
        Employee first = employee("Петров", "Backend-разработчик", 3, department.getId());
        Employee second = employee("Смирнова", "Аналитик", 2, department.getId());
        Project project = client.createProject("Проект", "Описание", start(), end()).orElseThrow();
        client.assignEmployeeToProject(project.getId(), first.getId(), "Техлид", start(), end());
        client.assignEmployeeToProject(project.getId(), second.getId(), "Аналитик", start(), end());
        List<Assignment> assignments = client.getAssignmentsByProject(project.getId());
        assertEquals("Аналитик", assignments.get(0).getRole());
        assertEquals("Техлид", assignments.get(1).getRole());
    }

    @Test
    void assignmentNegativeScenarios() {
        Department department = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, department.getId());
        Employee second = employee("Смирнова", "Backend-разработчик", 2, department.getId());
        Project project = client.createProject("Проект", "Описание", start(), end()).orElseThrow();
        Assignment assignment = client.assignEmployeeToProject(project.getId(), employee.getId(),
                "Разработчик", start(), end()).orElseThrow();

        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(null, employee.getId(), "Разработчик", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), null, "Разработчик", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), employee.getId(), " ", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), employee.getId(), "Разработчик", null, end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), employee.getId(), "Разработчик", start(), null));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), employee.getId(), "Разработчик", end(), start()));
        assertThrows(EntityNotFoundException.class,
                () -> client.assignEmployeeToProject(UUID.randomUUID(), employee.getId(), "Разработчик", start(), end()));
        assertThrows(EntityNotFoundException.class,
                () -> client.assignEmployeeToProject(project.getId(), UUID.randomUUID(), "Разработчик", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), employee.getId(), "Разработчик", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), second.getId(), "Разработчик",
                        start().minusDays(1), end()));
        assertThrows(ValidationException.class,
                () -> client.assignEmployeeToProject(project.getId(), second.getId(), "Разработчик",
                        start(), end().plusDays(1)));

        assertThrows(ValidationException.class, () -> client.getAssignmentById(null));
        assertFalse(client.getAssignmentById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.getAssignmentsByProject(null));
        assertThrows(EntityNotFoundException.class, () -> client.getAssignmentsByProject(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.getAssignmentsByEmployee(null));
        assertThrows(EntityNotFoundException.class, () -> client.getAssignmentsByEmployee(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.updateAssignment(assignment.getId(), "", start(), end()));
        assertThrows(ValidationException.class,
                () -> client.updateAssignment(assignment.getId(), "Роль", end(), start()));
        assertThrows(ValidationException.class,
                () -> client.updateAssignment(assignment.getId(), "Роль", start().minusDays(1), end()));
        assertThrows(ValidationException.class,
                () -> client.updateAssignment(assignment.getId(), "Роль", start(), end().plusDays(1)));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateAssignment(UUID.randomUUID(), "Роль", start(), end()));
        assertThrows(ValidationException.class, () -> client.deleteAssignment(null));
        assertThrows(EntityNotFoundException.class, () -> client.deleteAssignment(UUID.randomUUID()));
    }

    @Test
    void deleteProjectCascadesAssignmentsButKeepsEmployees() {
        Department department = department("Backend");
        Employee employee = employee("Петров", "Backend-разработчик", 3, department.getId());
        Project project = client.createProject("Проект", "Описание", start(), end()).orElseThrow();
        Assignment assignment = client.assignEmployeeToProject(project.getId(), employee.getId(),
                "Разработчик", start(), end()).orElseThrow();

        assertTrue(client.deleteProject(project.getId()));

        assertFalse(client.getProjectById(project.getId()).isPresent());
        assertFalse(client.getAssignmentById(assignment.getId()).isPresent());
        assertTrue(client.getEmployeeById(employee.getId()).isPresent());
    }
}
