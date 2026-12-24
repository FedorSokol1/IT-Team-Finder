package ru.sfedu.itteamfinder.api.dto;

import ru.sfedu.itteamfinder.model.Employee;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Результат сопоставления специалиста с требованиями вакансии.
 */
public class CandidateMatch {

    private final Employee employee;
    private final double score;
    private final int matchedRequirements;
    private final int totalRequirements;
    private final List<String> details;

    public CandidateMatch(Employee employee, double score, int matchedRequirements,
                          int totalRequirements, List<String> details) {
        this.employee = employee;
        this.score = score;
        this.matchedRequirements = matchedRequirements;
        this.totalRequirements = totalRequirements;
        this.details = details == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(details));
    }

    public Employee getEmployee() {
        return employee;
    }

    /**
     * Оценка соответствия в процентах от 0 до 100.
     *
     * @return оценка соответствия
     */
    public double getScore() {
        return score;
    }

    public int getMatchedRequirements() {
        return matchedRequirements;
    }

    public int getTotalRequirements() {
        return totalRequirements;
    }

    /**
     * Пояснения по каждому требованию вакансии.
     *
     * @return список пояснений
     */
    public List<String> getDetails() {
        return details;
    }

    @Override
    public String toString() {
        return "CandidateMatch{employee=" + (employee == null ? null : employee.getFullName())
                + ", score=" + score + "%, matched=" + matchedRequirements + "/" + totalRequirements
                + ", details=" + details + "}";
    }
}
