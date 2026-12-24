package ru.sfedu.itteamfinder.model;

import ru.sfedu.itteamfinder.model.adapter.LocalDateTimeXmlAdapter;
import ru.sfedu.itteamfinder.model.adapter.UuidXmlAdapter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlElementWrapper;
import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import javax.xml.bind.annotation.XmlRootElement;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Запись истории изменения объекта, сохраняемая в коллекции MongoDB.
 */
@XmlRootElement(name = "historyContent")
@XmlAccessorType(XmlAccessType.FIELD)
public class HistoryContent implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "className")
    private String className;

    @XmlElement(name = "createdDate")
    @XmlJavaTypeAdapter(LocalDateTimeXmlAdapter.class)
    private LocalDateTime createdDate;

    @XmlElement(name = "actor")
    private String actor;

    @XmlElement(name = "methodName")
    private String methodName;

    @XmlElementWrapper(name = "object")
    private Map<String, Object> object = new LinkedHashMap<>();

    @XmlElement(name = "status")
    private HistoryStatus status;

    public HistoryContent() {
    }

    public HistoryContent(UUID id, String className, LocalDateTime createdDate,
                          String actor, String methodName, Map<String, Object> object,
                          HistoryStatus status) {
        this.id = id;
        this.className = className;
        this.createdDate = createdDate;
        this.actor = actor;
        this.methodName = methodName;
        this.object = object == null ? new LinkedHashMap<>() : new LinkedHashMap<>(object);
        this.status = status;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void setId(UUID id) {
        this.id = id;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getActor() {
        return actor;
    }

    public void setActor(String actor) {
        this.actor = actor;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public Map<String, Object> getObject() {
        return object;
    }

    public void setObject(Map<String, Object> object) {
        this.object = object == null ? new LinkedHashMap<>() : new LinkedHashMap<>(object);
    }

    public HistoryStatus getStatus() {
        return status;
    }

    public void setStatus(HistoryStatus status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        HistoryContent that = (HistoryContent) o;
        return Objects.equals(id, that.id)
                && Objects.equals(className, that.className)
                && Objects.equals(createdDate, that.createdDate)
                && Objects.equals(actor, that.actor)
                && Objects.equals(methodName, that.methodName)
                && Objects.equals(object, that.object)
                && status == that.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, className, createdDate, actor, methodName, object, status);
    }

    @Override
    public String toString() {
        return "HistoryContent{id=" + id + ", className='" + className + "', createdDate=" + createdDate
                + ", actor='" + actor + "', methodName='" + methodName + "', object=" + object
                + ", status=" + status + "}";
    }
}
