package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.api.dto.ApplicationDetails;
import ru.sfedu.itteamfinder.exception.EntityNotFoundException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.ApplicationStatus;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Vacancy;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Позитивные и негативные тесты API для откликов на вакансии.
 */
class ApplicationClientTest extends TestBase {

    private Department department;
    private Employee employee;
    private Employee secondEmployee;
    private Recruiter recruiter;
    private Vacancy vacancy;

    private void initReferences() {
        department = department("Backend");
        employee = employee("Петров Алексей", "Backend-разработчик", 4, department.getId());
        secondEmployee = employee("Смирнова Ольга", "Backend-разработчик", 2, department.getId());
        recruiter = recruiter("Иванова Мария");
        vacancy = client.createVacancy("Backend-разработчик", "Описание вакансии", recruiter.getId())
                .orElseThrow();
    }

    @Test
    void applicationCrudAndStatusTransitionsPositive() {
        initReferences();
        Application created = client.createApplication(vacancy.getId(), employee.getId()).orElseThrow();
        assertEquals(vacancy.getId(), created.getVacancyId());
        assertEquals(employee.getId(), created.getEmployeeId());
        assertEquals(ApplicationStatus.NEW, created.getStatus());
        assertEquals(today(), created.getCreatedAt());
        assertEquals(created, client.getApplicationById(created.getId()).orElseThrow());
        assertEquals(1, client.getAllApplications().size());
        assertEquals(1, client.viewApplications().size());
        assertEquals(1, client.getApplicationsByVacancy(vacancy.getId()).size());

        Application inReview = client.updateApplicationStatus(created.getId(), ApplicationStatus.IN_REVIEW)
                .orElseThrow();
        assertEquals(ApplicationStatus.IN_REVIEW, inReview.getStatus());
        assertEquals(1, client.viewApplicationsByStatus(ApplicationStatus.IN_REVIEW).size());
        assertTrue(client.viewApplicationsByStatus(ApplicationStatus.NEW).isEmpty());

        ApplicationDetails details = client.viewApplicationDetails(created.getId()).orElseThrow();
        assertEquals(created.getId(), details.getApplication().getId());
        assertEquals("Backend-разработчик", details.getVacancyTitle());
        assertEquals("Петров Алексей", details.getEmployeeFullName());
        assertEquals(employee.getEmail(), details.getEmployeeEmail());
        assertFalse(details.toString().isEmpty());

        Application accepted = client.updateApplicationStatus(created.getId(), ApplicationStatus.ACCEPTED)
                .orElseThrow();
        assertEquals(ApplicationStatus.ACCEPTED, accepted.getStatus());
        assertEquals(1, client.viewApplicationsByStatus(ApplicationStatus.ACCEPTED).size());

        assertTrue(client.deleteApplication(created.getId()));
        assertFalse(client.getApplicationById(created.getId()).isPresent());
        assertTrue(client.getAllApplications().isEmpty());
    }

    @Test
    void applicationRejectionPathAndSortingPositive() {
        initReferences();
        Application first = client.createApplication(vacancy.getId(), employee.getId()).orElseThrow();
        Application second = client.createApplication(vacancy.getId(), secondEmployee.getId()).orElseThrow();
        client.updateApplicationStatus(first.getId(), ApplicationStatus.REJECTED);
        assertEquals(1, client.viewApplicationsByStatus(ApplicationStatus.REJECTED).size());
        assertEquals(2, client.getAllApplications().size());
        // Оба отклика созданы в одну дату, поэтому проверяем состав выборки без привязки к порядку.
        assertTrue(client.getAllApplications().stream().anyMatch(a -> a.getId().equals(first.getId())));
        assertTrue(client.getAllApplications().stream().anyMatch(a -> a.getId().equals(second.getId())));
    }

    @Test
    void createApplicationNegativeScenarios() {
        initReferences();
        assertThrows(ValidationException.class, () -> client.createApplication(null, employee.getId()));
        assertThrows(ValidationException.class, () -> client.createApplication(vacancy.getId(), null));
        assertThrows(EntityNotFoundException.class,
                () -> client.createApplication(UUID.randomUUID(), employee.getId()));
        assertThrows(EntityNotFoundException.class,
                () -> client.createApplication(vacancy.getId(), UUID.randomUUID()));

        client.createApplication(vacancy.getId(), employee.getId());
        assertThrows(ValidationException.class, () -> client.createApplication(vacancy.getId(), employee.getId()));

        client.closeVacancy(vacancy.getId());
        assertThrows(ValidationException.class, () -> client.createApplication(vacancy.getId(), secondEmployee.getId()));
    }

    @Test
    void statusTransitionNegativeScenarios() {
        initReferences();
        Application application = client.createApplication(vacancy.getId(), employee.getId()).orElseThrow();

        assertThrows(ValidationException.class, () -> client.updateApplicationStatus(null, ApplicationStatus.NEW));
        assertThrows(ValidationException.class, () -> client.updateApplicationStatus(application.getId(), null));
        assertThrows(EntityNotFoundException.class,
                () -> client.updateApplicationStatus(UUID.randomUUID(), ApplicationStatus.IN_REVIEW));
        assertThrows(ValidationException.class,
                () -> client.updateApplicationStatus(application.getId(), ApplicationStatus.NEW));
        assertThrows(ValidationException.class,
                () -> client.updateApplicationStatus(application.getId(), ApplicationStatus.ACCEPTED));

        client.updateApplicationStatus(application.getId(), ApplicationStatus.IN_REVIEW);
        assertThrows(ValidationException.class,
                () -> client.updateApplicationStatus(application.getId(), ApplicationStatus.IN_REVIEW));
        assertThrows(ValidationException.class,
                () -> client.updateApplicationStatus(application.getId(), ApplicationStatus.NEW));

        client.updateApplicationStatus(application.getId(), ApplicationStatus.REJECTED);
        assertThrows(ValidationException.class,
                () -> client.updateApplicationStatus(application.getId(), ApplicationStatus.ACCEPTED));
        assertThrows(ValidationException.class,
                () -> client.updateApplicationStatus(application.getId(), ApplicationStatus.NEW));
        assertEquals(ApplicationStatus.REJECTED, client.getApplicationById(application.getId()).orElseThrow().getStatus());
    }

    @Test
    void applicationQueryNegativeScenarios() {
        initReferences();
        Application application = client.createApplication(vacancy.getId(), employee.getId()).orElseThrow();

        assertThrows(ValidationException.class, () -> client.getApplicationById(null));
        assertFalse(client.getApplicationById(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.viewApplicationsByStatus(null));
        assertThrows(ValidationException.class, () -> client.viewApplicationDetails(null));
        assertFalse(client.viewApplicationDetails(UUID.randomUUID()).isPresent());
        assertThrows(ValidationException.class, () -> client.getApplicationsByVacancy(null));
        assertThrows(EntityNotFoundException.class, () -> client.getApplicationsByVacancy(UUID.randomUUID()));
        assertThrows(ValidationException.class, () -> client.deleteApplication(null));
        assertThrows(EntityNotFoundException.class, () -> client.deleteApplication(UUID.randomUUID()));
        assertTrue(client.getApplicationById(application.getId()).isPresent());
    }
}
