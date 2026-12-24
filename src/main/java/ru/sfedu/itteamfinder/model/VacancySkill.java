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
 * Требование вакансии к навыку и минимальному уровню владения (1–5).
 */
@XmlRootElement(name = "vacancySkill")
@XmlAccessorType(XmlAccessType.FIELD)
public class VacancySkill implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "vacancyId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID vacancyId;

    @XmlElement(name = "skillId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID skillId;

    @XmlElement(name = "requiredLevel")
    private int requiredLevel;

    public VacancySkill() {
    }

    public VacancySkill(UUID id, UUID vacancyId, UUID skillId, int requiredLevel) {
        this.id = id;
        this.vacancyId = vacancyId;
        this.skillId = skillId;
        this.requiredLevel = requiredLevel;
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

    public UUID getSkillId() {
        return skillId;
    }

    public void setSkillId(UUID skillId) {
        this.skillId = skillId;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public void setRequiredLevel(int requiredLevel) {
        this.requiredLevel = requiredLevel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        VacancySkill that = (VacancySkill) o;
        return requiredLevel == that.requiredLevel
                && Objects.equals(id, that.id)
                && Objects.equals(vacancyId, that.vacancyId)
                && Objects.equals(skillId, that.skillId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, vacancyId, skillId, requiredLevel);
    }

    @Override
    public String toString() {
        return "VacancySkill{id=" + id + ", vacancyId=" + vacancyId + ", skillId=" + skillId
                + ", requiredLevel=" + requiredLevel + "}";
    }
}
