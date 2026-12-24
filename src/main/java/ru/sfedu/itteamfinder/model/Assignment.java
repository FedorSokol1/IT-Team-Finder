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
 * Назначение сотрудника на проект с указанием роли и периода участия.
 */
@XmlRootElement(name = "assignment")
@XmlAccessorType(XmlAccessType.FIELD)
public class Assignment implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "projectId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID projectId;

    @XmlElement(name = "employeeId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID employeeId;

    @XmlElement(name = "role")
    private String role;

    @XmlElement(name = "startDate")
    @XmlJavaTypeAdapter(LocalDateXmlAdapter.class)
    private LocalDate startDate;

    @XmlElement(name = "endDate")
    @XmlJavaTypeAdapter(LocalDateXmlAdapter.class)
    private LocalDate endDate;

    public Assignment() {
    }

    public Assignment(UUID id, UUID projectId, UUID employeeId, String role,
                      LocalDate startDate, LocalDate endDate) {
        this.id = id;
        this.projectId = projectId;
        this.employeeId = employeeId;
        this.role = role;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public void setProjectId(UUID projectId) {
        this.projectId = projectId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(UUID employeeId) {
        this.employeeId = employeeId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Assignment that = (Assignment) o;
        return Objects.equals(id, that.id)
                && Objects.equals(projectId, that.projectId)
                && Objects.equals(employeeId, that.employeeId)
                && Objects.equals(role, that.role)
                && Objects.equals(startDate, that.startDate)
                && Objects.equals(endDate, that.endDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, projectId, employeeId, role, startDate, endDate);
    }

    @Override
    public String toString() {
        return "Assignment{id=" + id + ", projectId=" + projectId + ", employeeId=" + employeeId
                + ", role='" + role + "', startDate=" + startDate + ", endDate=" + endDate + "}";
    }
}
