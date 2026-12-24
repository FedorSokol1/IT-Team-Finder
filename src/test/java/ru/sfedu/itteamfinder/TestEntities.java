package ru.sfedu.itteamfinder;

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
import ru.sfedu.itteamfinder.model.VacancySkill;
import ru.sfedu.itteamfinder.model.VacancyStatus;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Фабрика тестовых сущностей для проверки CRUD-провайдеров CSV, XML и JDBC.
 */
final class TestEntities {

    private TestEntities() {
    }

    static Department department() {
        return new Department(UUID.randomUUID(), "Backend-разработка; кавычки \"тест\"",
                "Описание с запятой, кавычками \"и переносом\"");
    }

    static Department updatedDepartment(Department source) {
        return new Department(source.getId(), "Платформенная разработка", "Новое описание");
    }

    static Recruiter recruiter() {
        return new Recruiter(UUID.randomUUID(), "Иванова Мария", "maria@example.com", "IT-рекрутинг");
    }

    static Recruiter updatedRecruiter(Recruiter source) {
        return new Recruiter(source.getId(), "Иванова Мария Сергеевна", "maria.new@example.com",
                "Технический рекрутинг");
    }

    static Skill skill() {
        return new Skill(UUID.randomUUID(), "Java", "Языки программирования");
    }

    static Skill updatedSkill(Skill source) {
        return new Skill(source.getId(), "Java 17", "Backend");
    }

    static Employee employee(UUID departmentId) {
        return new Employee(UUID.randomUUID(), "Петров Алексей", "petrov@example.com",
                "Backend-разработчик", 5, departmentId);
    }

    static Employee updatedEmployee(Employee source) {
        return new Employee(source.getId(), "Петров Алексей Иванович", "petrov.new@example.com",
                "Ведущий разработчик", 6, source.getDepartmentId());
    }

    static EmployeeSkill employeeSkill(UUID employeeId, UUID skillId) {
        return new EmployeeSkill(UUID.randomUUID(), employeeId, skillId, 4, 36);
    }

    static EmployeeSkill updatedEmployeeSkill(EmployeeSkill source) {
        return new EmployeeSkill(source.getId(), source.getEmployeeId(), source.getSkillId(), 5, 48);
    }

    static Vacancy vacancy(UUID recruiterId) {
        return new Vacancy(UUID.randomUUID(), "Backend-разработчик",
                "Разработка сервисов на Java", VacancyStatus.OPEN, recruiterId, LocalDate.of(2026, 12, 1));
    }

    static Vacancy updatedVacancy(Vacancy source) {
        return new Vacancy(source.getId(), "Senior Backend-разработчик", "Обновлённое описание",
                VacancyStatus.CLOSED, source.getRecruiterId(), source.getCreatedAt());
    }

    static VacancySkill vacancySkill(UUID vacancyId, UUID skillId) {
        return new VacancySkill(UUID.randomUUID(), vacancyId, skillId, 4);
    }

    static VacancySkill updatedVacancySkill(VacancySkill source) {
        return new VacancySkill(source.getId(), source.getVacancyId(), source.getSkillId(), 5);
    }

    static Application application(UUID vacancyId, UUID employeeId) {
        return new Application(UUID.randomUUID(), vacancyId, employeeId, LocalDate.of(2026, 12, 10),
                ApplicationStatus.NEW);
    }

    static Application updatedApplication(Application source) {
        return new Application(source.getId(), source.getVacancyId(), source.getEmployeeId(),
                source.getCreatedAt(), ApplicationStatus.IN_REVIEW);
    }

    static Project project() {
        return new Project(UUID.randomUUID(), "Портал подбора команд",
                "Описание проекта", LocalDate.of(2026, 12, 1), LocalDate.of(2027, 3, 1));
    }

    static Project updatedProject(Project source) {
        return new Project(source.getId(), "Портал подбора IT-команд", "Обновлённое описание",
                LocalDate.of(2026, 12, 15), LocalDate.of(2027, 4, 15));
    }

    static Assignment assignment(UUID projectId, UUID employeeId) {
        return new Assignment(UUID.randomUUID(), projectId, employeeId, "Техлид",
                LocalDate.of(2026, 12, 15), LocalDate.of(2027, 2, 15));
    }

    static Assignment updatedAssignment(Assignment source) {
        return new Assignment(source.getId(), source.getProjectId(), source.getEmployeeId(),
                "Архитектор", LocalDate.of(2026, 12, 20), LocalDate.of(2027, 2, 20));
    }
}
