package ru.sfedu.itteamfinder.model;

import ru.sfedu.itteamfinder.model.adapter.LocalDateXmlAdapter;
import ru.sfedu.itteamfinder.model.adapter.UuidXmlAdapter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import javax.xml.bind.annotation.XmlRootElement;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Отклик специалиста на вакансию.
 */
@XmlRootElement(name = "application")
@XmlAccessorType(XmlAccessType.FIELD)
public class Application implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "vacancyId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID vacancyId;

    @XmlElement(name = "employeeId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID employeeId;

    @XmlElement(name = "createdAt")
    @XmlJavaTypeAdapter(LocalDateXmlAdapter.class)
    private LocalDate createdAt;

    @XmlElement(name = "status")
    private ApplicationStatus status;

    public Application() {
    }

    public Application(UUID id, UUID vacancyId, UUID employeeId,
                       LocalDate createdAt, ApplicationStatus status) {
        this.id = id;
        this.vacancyId = vacancyId;
        this.employeeId = employeeId;
        this.createdAt = createdAt;
        this.status = status;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getVacancyId() {
        return vacancyId;
    }

    public void setVacancyId(UUID vacancyId) {
        this.vacancyId = vacancyId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(UUID employeeId) {
        this.employeeId = employeeId;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDate createdAt) {
        this.createdAt = createdAt;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Application that = (Application) o;
        return Objects.equals(id, that.id)
                && Objects.equals(vacancyId, that.vacancyId)
                && Objects.equals(employeeId, that.employeeId)
                && Objects.equals(createdAt, that.createdAt)
                && status == that.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, vacancyId, employeeId, createdAt, status);
    }

    @Override
    public String toString() {
        return "Application{id=" + id + ", vacancyId=" + vacancyId + ", employeeId=" + employeeId
                + ", createdAt=" + createdAt + ", status=" + status + "}";
    }
}
