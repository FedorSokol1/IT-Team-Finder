package ru.sfedu.itteamfinder.model;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.Objects;
import java.util.UUID;

/**
 * Рекрутер (HR-менеджер), отвечающий за ведение вакансий.
 */
@XmlRootElement(name = "recruiter")
@XmlAccessorType(XmlAccessType.FIELD)
public class Recruiter extends Person {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "specialization")
    private String specialization;

    public Recruiter() {
        super();
    }

    public Recruiter(UUID id, String fullName, String email, String specialization) {
        super(id, fullName, email);
        this.specialization = specialization;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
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
        Recruiter recruiter = (Recruiter) o;
        return Objects.equals(specialization, recruiter.specialization);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), specialization);
    }

    @Override
    public String toString() {
        return "Recruiter{id=" + getId() + ", fullName='" + getFullName() + "', email='" + getEmail()
                + "', specialization='" + specialization + "'}";
    }
}
