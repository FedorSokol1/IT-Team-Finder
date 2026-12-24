package ru.sfedu.itteamfinder.model;

import ru.sfedu.itteamfinder.model.adapter.UuidXmlAdapter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.util.Objects;
import java.util.UUID;

/**
 * Абстрактная сущность «Человек» — общие данные сотрудника и рекрутера.
 */
@XmlAccessorType(XmlAccessType.FIELD)
public abstract class Person implements Identifiable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "id")
    @XmlJavaTypeAdapter(UuidXmlAdapter.class)
    private UUID id;

    @XmlElement(name = "fullName")
    private String fullName;

    @XmlElement(name = "email")
    private String email;

    protected Person() {
    }

    protected Person(UUID id, String fullName, String email) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void setId(UUID id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Person person = (Person) o;
        return Objects.equals(id, person.id)
                && Objects.equals(fullName, person.fullName)
                && Objects.equals(email, person.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fullName, email);
    }

    @Override
    public String toString() {
        return "Person{id=" + id + ", fullName='" + fullName + "', email='" + email + "'}";
    }
}
