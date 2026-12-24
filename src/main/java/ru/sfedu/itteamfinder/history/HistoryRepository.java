package ru.sfedu.itteamfinder.history;

import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Репозиторий истории изменений объектов (MongoDB-хранилище).
 */
public interface HistoryRepository {

    /**
     * Сохраняет запись истории.
     *
     * @param content запись истории
     */
    void save(HistoryContent content);

    /**
     * Находит запись истории по идентификатору.
     *
     * @param id идентификатор записи
     * @return запись истории
     */
    Optional<HistoryContent> findById(UUID id);

    /**
     * Возвращает все записи истории.
     *
     * @return список записей
     */
    List<HistoryContent> findAll();

    /**
     * Возвращает записи по имени класса сущности.
     *
     * @param className простое имя класса
     * @return список записей
     */
    List<HistoryContent> findByClassName(String className);

    /**
     * Возвращает записи по имени пользователя (actor).
     *
     * @param actor пользователь
     * @return список записей
     */
    List<HistoryContent> findByActor(String actor);

    /**
     * Возвращает записи по статусу операции.
     *
     * @param status статус
     * @return список записей
     */
    List<HistoryContent> findByStatus(HistoryStatus status);

    /**
     * Возвращает записи, относящиеся к объекту с указанным идентификатором.
     *
     * @param objectId идентификатор объекта предметной области
     * @return список записей
     */
    List<HistoryContent> findByObjectId(UUID objectId);

    /**
     * Возвращает количество записей истории.
     *
     * @return количество записей
     */
    long count();

    /**
     * Удаляет все записи истории.
     */
    void clear();
}
