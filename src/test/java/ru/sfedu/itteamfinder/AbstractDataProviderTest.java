package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.data.DataProviderRegistry;
import ru.sfedu.itteamfinder.data.IDataProvider;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.EmployeeSkill;
import ru.sfedu.itteamfinder.model.Identifiable;
import ru.sfedu.itteamfinder.model.Project;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;
import ru.sfedu.itteamfinder.model.VacancySkill;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Общий набор тестов CRUD для всех реализаций IDataProvider.
 * Наследуется тестами CSV-, XML- и JDBC-провайдеров.
 */
abstract class AbstractDataProviderTest extends TestBase {

    protected abstract StorageType storageType();

    protected DataProviderRegistry registry() {
        return new DataProviderRegistry(config, storageType());
    }

    @Test
    void crudWorksForAllTenEntities() {
        DataProviderRegistry registry = registry();

        Department department = TestEntities.department();
        verifyCrud(registry, Department.class, department, TestEntities.updatedDepartment(department));

        Recruiter recruiter = TestEntities.recruiter();
        verifyCrud(registry, Recruiter.class, recruiter, TestEntities.updatedRecruiter(recruiter));

        Skill skill = TestEntities.skill();
        verifyCrud(registry, Skill.class, skill, TestEntities.updatedSkill(skill));

        Employee employee = TestEntities.employee(department.getId());
        verifyCrud(registry, Employee.class, employee, TestEntities.updatedEmployee(employee));

        EmployeeSkill employeeSkill = TestEntities.employeeSkill(employee.getId(), skill.getId());
        verifyCrud(registry, EmployeeSkill.class, employeeSkill,
                TestEntities.updatedEmployeeSkill(employeeSkill));

        Vacancy vacancy = TestEntities.vacancy(recruiter.getId());
        verifyCrud(registry, Vacancy.class, vacancy, TestEntities.updatedVacancy(vacancy));

        VacancySkill vacancySkill = TestEntities.vacancySkill(vacancy.getId(), skill.getId());
        verifyCrud(registry, VacancySkill.class, vacancySkill, TestEntities.updatedVacancySkill(vacancySkill));

        Application application = TestEntities.application(vacancy.getId(), employee.getId());
        verifyCrud(registry, Application.class, application, TestEntities.updatedApplication(application));

        Project project = TestEntities.project();
        verifyCrud(registry, Project.class, project, TestEntities.updatedProject(project));

        Assignment assignment = TestEntities.assignment(project.getId(), employee.getId());
        verifyCrud(registry, Assignment.class, assignment, TestEntities.updatedAssignment(assignment));
    }

    private <T extends Identifiable> void verifyCrud(DataProviderRegistry registry, Class<T> clazz,
                                                    T entity, T updated) {
        IDataProvider<T> provider = registry.get(clazz);
        provider.initDataSource();
        assertTrue(provider.getAllRecords().isEmpty(), clazz.getSimpleName() + ": изначально пусто");

        T saved = provider.saveRecord(entity);
        assertEquals(entity, saved, clazz.getSimpleName() + ": saveRecord");
        assertEquals(entity, provider.getRecordById(entity.getId()).orElseThrow(),
                clazz.getSimpleName() + ": getRecordById");
        assertEquals(1, provider.getAllRecords().size(), clazz.getSimpleName() + ": getAllRecords");

        T updatedResult = provider.updateRecord(updated);
        assertEquals(updated, updatedResult, clazz.getSimpleName() + ": updateRecord");
        assertEquals(updated, provider.getRecordById(entity.getId()).orElseThrow(),
                clazz.getSimpleName() + ": чтение после обновления");

        assertTrue(provider.deleteRecord(entity), clazz.getSimpleName() + ": deleteRecord(T)");
        assertFalse(provider.getRecordById(entity.getId()).isPresent(),
                clazz.getSimpleName() + ": запись удалена");
        assertTrue(provider.getAllRecords().isEmpty(), clazz.getSimpleName() + ": список пуст после удаления");
        assertFalse(provider.deleteRecord(entity.getId()),
                clazz.getSimpleName() + ": повторное удаление возвращает false");
    }

    @Test
    void duplicateSaveAndMissingRecordOperationsThrowDataAccessException() {
        IDataProvider<Department> provider = registry().get(Department.class);
        provider.initDataSource();
        Department department = TestEntities.department();
        provider.saveRecord(department);
        assertThrows(DataAccessException.class, () -> provider.saveRecord(department));

        Department unknown = TestEntities.department();
        assertThrows(DataAccessException.class, () -> provider.updateRecord(unknown));
        assertFalse(provider.deleteRecord(UUID.randomUUID()));
        assertThrows(DataAccessException.class, () -> provider.saveRecord(null));
        assertThrows(DataAccessException.class, () -> provider.updateRecord(null));
        assertEquals(1, provider.getAllRecords().size());
    }

    @Test
    void dataSurvivesProviderReinitialization() {
        DataProviderRegistry first = registry();
        Department department = TestEntities.department();
        first.get(Department.class).saveRecord(department);

        DataProviderRegistry second = registry();
        assertEquals(department, second.get(Department.class)
                .getRecordById(department.getId()).orElseThrow());
    }
}
