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
 * Связь сотрудника с навыком: уровень владения (1–5) и опыт в месяцах.
 */
@XmlRootElement(name = "employeeSkill")
@XmlAccessorType(XmlAccessType.FIELD)
public class EmployeeSkill implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "employeeId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID employeeId;

    @XmlElement(name = "skillId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID skillId;

    @XmlElement(name = "proficiencyLevel")
    private int proficiencyLevel;

    @XmlElement(name = "experienceMonths")
    private int experienceMonths;

    public EmployeeSkill() {
    }

    public EmployeeSkill(UUID id, UUID employeeId, UUID skillId, int proficiencyLevel, int experienceMonths) {
        this.id = id;
        this.employeeId = employeeId;
        this.skillId = skillId;
        this.proficiencyLevel = proficiencyLevel;
        this.experienceMonths = experienceMonths;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(UUID employeeId) {
        this.employeeId = employeeId;
    }

    public UUID getSkillId() {
        return skillId;
    }

    public void setSkillId(UUID skillId) {
        this.skillId = skillId;
    }

    public int getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(int proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public int getExperienceMonths() {
        return experienceMonths;
    }

    public void setExperienceMonths(int experienceMonths) {
        this.experienceMonths = experienceMonths;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EmployeeSkill that = (EmployeeSkill) o;
        return proficiencyLevel == that.proficiencyLevel
                && experienceMonths == that.experienceMonths
                && Objects.equals(id, that.id)
                && Objects.equals(employeeId, that.employeeId)
                && Objects.equals(skillId, that.skillId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, employeeId, skillId, proficiencyLevel, experienceMonths);
    }

    @Override
    public String toString() {
        return "EmployeeSkill{id=" + id + ", employeeId=" + employeeId + ", skillId=" + skillId
                + ", proficiencyLevel=" + proficiencyLevel + ", experienceMonths=" + experienceMonths + "}";
    }
}
