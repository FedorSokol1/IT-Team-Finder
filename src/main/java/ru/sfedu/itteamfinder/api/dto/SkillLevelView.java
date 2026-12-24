package ru.sfedu.itteamfinder.api.dto;

import java.util.UUID;

/**
 * Представление навыка сотрудника для карточки специалиста.
 */
public class SkillLevelView {

    private final UUID employeeSkillId;
    private final UUID skillId;
    private final String skillName;
    private final String category;
    private final int proficiencyLevel;
    private final int experienceMonths;

    public SkillLevelView(UUID employeeSkillId, UUID skillId, String skillName,
                          String category, int proficiencyLevel, int experienceMonths) {
        this.employeeSkillId = employeeSkillId;
        this.skillId = skillId;
        this.skillName = skillName;
        this.category = category;
        this.proficiencyLevel = proficiencyLevel;
        this.experienceMonths = experienceMonths;
    }

    public UUID getEmployeeSkillId() {
        return employeeSkillId;
    }

    public UUID getSkillId() {
        return skillId;
    }

    public String getSkillName() {
        return skillName;
    }

    public String getCategory() {
        return category;
    }

    public int getProficiencyLevel() {
        return proficiencyLevel;
    }

    public int getExperienceMonths() {
        return experienceMonths;
    }

    @Override
    public String toString() {
        return skillName + " (уровень " + proficiencyLevel + ", опыт " + experienceMonths + " мес.)";
    }
}
