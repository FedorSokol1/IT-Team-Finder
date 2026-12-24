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
 * Вакансия: название, описание, статус, ответственный рекрутер и дата создания.
 */
@XmlRootElement(name = "vacancy")
@XmlAccessorType(XmlAccessType.FIELD)
public class Vacancy implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "title")
    private String title;

    @XmlElement(name = "description")
    private String description;

    @XmlElement(name = "status")
    private VacancyStatus status;

    @XmlElement(name = "recruiterId")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID recruiterId;

    @XmlElement(name = "createdAt")
    @XmlJavaTypeAdapter(LocalDateXmlAdapter.class)
    private LocalDate createdAt;

    public Vacancy() {
    }

    public Vacancy(UUID id, String title, String description, VacancyStatus status,
                   UUID recruiterId, LocalDate createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.recruiterId = recruiterId;
        this.createdAt = createdAt;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void setId(UUID id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public VacancyStatus getStatus() {
        return status;
    }

    public void setStatus(VacancyStatus status) {
        this.status = status;
    }

    public UUID getRecruiterId() {
        return recruiterId;
    }

    public void setRecruiterId(UUID recruiterId) {
        this.recruiterId = recruiterId;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDate createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Vacancy vacancy = (Vacancy) o;
        return Objects.equals(id, vacancy.id)
                && Objects.equals(title, vacancy.title)
                && Objects.equals(description, vacancy.description)
                && status == vacancy.status
                && Objects.equals(recruiterId, vacancy.recruiterId)
                && Objects.equals(createdAt, vacancy.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, status, recruiterId, createdAt);
    }

    @Override
    public String toString() {
        return "Vacancy{id=" + id + ", title='" + title + "', description='" + description
                + "', status=" + status + ", recruiterId=" + recruiterId + ", createdAt=" + createdAt + "}";
    }
}
