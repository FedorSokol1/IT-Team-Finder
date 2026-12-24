package ru.sfedu.itteamfinder.api.dto;

import ru.sfedu.itteamfinder.model.Application;

/**
 * Детальная информация об отклике: отклик, вакансия и специалист.
 */
public class ApplicationDetails {

    private final Application application;
    private final String vacancyTitle;
    private final String employeeFullName;
    private final String employeeEmail;

    public ApplicationDetails(Application application, String vacancyTitle,
                              String employeeFullName, String employeeEmail) {
        this.application = application;
        this.vacancyTitle = vacancyTitle;
        this.employeeFullName = employeeFullName;
        this.employeeEmail = employeeEmail;
    }

    public Application getApplication() {
        return application;
    }

    public String getVacancyTitle() {
        return vacancyTitle;
    }

    public String getEmployeeFullName() {
        return employeeFullName;
    }

    public String getEmployeeEmail() {
        return employeeEmail;
    }

    @Override
    public String toString() {
        return "ApplicationDetails{application=" + application + ", vacancyTitle='" + vacancyTitle
                + "', employeeFullName='" + employeeFullName + "', employeeEmail='" + employeeEmail + "'}";
    }
}
