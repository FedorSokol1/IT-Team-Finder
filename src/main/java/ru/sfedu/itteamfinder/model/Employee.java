package ru.sfedu.itteamfinder.model;

import ru.sfedu.itteamfinder.model.adapter.UuidXmlAdapter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.Objects;
import java.util.UUID;

/**
 * IT-специалист (сотрудник). Наследует общие данные человека.
 */
@XmlRootElement(name = "employee")
@XmlAccessorType(XmlAccessType.FIELD)
public class Employee extends Person {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "position")
    private String position;

    @XmlElement(name = "experienceYears")
    private int experienceYears;

    @XmlElement(name = "departmentId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID departmentId;

    public Employee() {
        super();
    }

    public Employee(UUID id, String fullName, String email, String position,
                    int experienceYears, UUID departmentId) {
        super(id, fullName, email);
        this.position = position;
        this.experienceYears = experienceYears;
        this.departmentId = departmentId;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(UUID departmentId) {
        this.departmentId = departmentId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }
        Employee employee = (Employee) o;
        return experienceYears == employee.experienceYears
                && Objects.equals(position, employee.position)
                && Objects.equals(departmentId, employee.departmentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), position, experienceYears, departmentId);
    }

    @Override
    public String toString() {
        return "Employee{id=" + getId() + ", fullName='" + getFullName() + "', email='" + getEmail()
                + "', position='" + position + "', experienceYears=" + experienceYears
                + ", departmentId=" + departmentId + "}";
    }
}
