package ru.sfedu.itteamfinder.model;

import java.io.Serializable;
import java.util.UUID;

/**
 * Общий контракт сущностей предметной области, имеющих уникальный идентификатор.
 */
public interface Identifiable extends Serializable {

    /**
     * Возвращает уникальный идентификатор сущности.
     *
     * @return идентификатор сущности
     */
    UUID getId();

    /**
     * Устанавливает уникальный идентификатор сущности.
     *
     * @param id новый идентификатор
     */
    void setId(UUID id);
}
