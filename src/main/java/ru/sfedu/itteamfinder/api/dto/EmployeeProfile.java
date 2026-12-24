package ru.sfedu.itteamfinder.api.dto;

import ru.sfedu.itteamfinder.model.Employee;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Карточка специалиста: данные сотрудника, подразделение и список навыков.
 */
public class EmployeeProfile {

    private final Employee employee;
    private final String departmentName;
    private final List<SkillLevelView> skills;

    public EmployeeProfile(Employee employee, String departmentName, List<SkillLevelView> skills) {
        this.employee = employee;
        this.departmentName = departmentName;
        this.skills = skills == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(skills));
    }

    public Employee getEmployee() {
        return employee;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public List<SkillLevelView> getSkills() {
        return skills;
    }

    @Override
    public String toString() {
        return "EmployeeProfile{employee=" + employee + ", departmentName='" + departmentName
                + "', skills=" + skills + "}";
    }
}
