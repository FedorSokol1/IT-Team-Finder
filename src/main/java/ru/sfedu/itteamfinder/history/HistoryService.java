package ru.sfedu.itteamfinder.history;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.exception.HistoryException;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;
import ru.sfedu.itteamfinder.model.Identifiable;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Сервис ведения истории изменений объектов.
 * Формирует снимок состояния сущности и сохраняет его через {@link HistoryRepository}.
 */
public class HistoryService {

    private static final Logger LOG = LogManager.getLogger(HistoryService.class);

    private final HistoryRepository repository;
    private final HistoryConverter converter;
    private final String actor;

    /**
     * Создаёт сервис с пользователем по умолчанию {@code system}.
     *
     * @param repository репозиторий истории
     */
    public HistoryService(HistoryRepository repository) {
        this(repository, Constants.DEFAULT_ACTOR);
    }

    /**
     * Создаёт сервис с заданным пользователем.
     *
     * @param repository репозиторий истории
     * @param actor имя пользователя, выполняющего операции
     */
    public HistoryService(HistoryRepository repository, String actor) {
        this.repository = repository;
        this.converter = new HistoryConverter();
        this.actor = actor == null || actor.trim().isEmpty() ? Constants.DEFAULT_ACTOR : actor.trim();
    }

    /**
     * Сохраняет успешную операцию над сущностью, автоматически определяя класс и состояние.
     *
     * @param methodName имя метода API
     * @param entity сущность или карта состояния
     */
    public void recordSuccess(String methodName, Object entity) {
        String className = entity == null ? "Unknown" : entity.getClass().getSimpleName();
        record(methodName, className, entity, HistoryStatus.SUCCESS);
    }

    /**
     * Сохраняет запись истории с явно заданным классом и состоянием.
     *
     * @param methodName имя метода API
     * @param className имя класса сущности
     * @param payload состояние сущности или карта параметров
     * @param status статус операции
     */
    public void record(String methodName, String className, Object payload, HistoryStatus status) {
        try {
            Map<String, Object> state = converter.objectToMap(payload);
            if (!(payload instanceof Identifiable) && payload != null
                    && !(payload instanceof Map<?, ?>)) {
                state = converter.objectToMap(payload);
            }
            HistoryContent content = new HistoryContent(
                    UUID.randomUUID(),
                    className,
                    LocalDateTime.now(),
                    actor,
                    methodName,
                    state,
                    status
            );
            repository.save(content);
            LOG.debug("HistoryService: записана история method={}, className={}, status={}, id={}",
                    methodName, className, status, content.getId());
        } catch (Exception ex) {
            // Ошибка вспомогательной подсистемы истории не должна прерывать бизнес-операцию.
            LOG.error("HistoryService: не удалось сохранить историю method={}, className={}",
                    methodName, className, ex);
        }
    }

    /**
     * Сохраняет запись о неуспешной операции.
     *
     * @param methodName имя метода API
     * @param className имя класса сущности
     * @param objectId идентификатор объекта (может быть null)
     * @param context контекст операции (входные параметры)
     * @param error причина ошибки
     */
    public void recordFailure(String methodName, String className, UUID objectId,
                              Map<String, Object> context, Throwable error) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (context != null) {
            payload.putAll(context);
        }
        if (objectId != null && !payload.containsKey("id")) {
            payload.put("id", objectId.toString());
        }
        if (error != null) {
            payload.put("error", error.getMessage());
            payload.put("exception", error.getClass().getSimpleName());
        }
        record(methodName, className == null ? "Unknown" : className, payload, HistoryStatus.FAULT);
    }

    /**
     * Возвращает все записи истории.
     *
     * @return список записей
     */
    public List<HistoryContent> getAllHistory() {
        try {
            return repository.findAll();
        } catch (HistoryException ex) {
            LOG.error("HistoryService: ошибка получения истории", ex);
            throw ex;
        }
    }

    /**
     * Возвращает записи истории по имени класса.
     *
     * @param className простое имя класса
     * @return список записей
     */
    public List<HistoryContent> getHistoryByClassName(String className) {
        return repository.findByClassName(className);
    }

    /**
     * Возвращает записи истории по статусу.
     *
     * @param status статус
     * @return список записей
     */
    public List<HistoryContent> getHistoryByStatus(HistoryStatus status) {
        return repository.findByStatus(status);
    }

    /**
     * Возвращает записи истории по идентификатору объекта.
     *
     * @param objectId идентификатор объекта
     * @return список записей
     */
    public List<HistoryContent> getHistoryForObject(UUID objectId) {
        return repository.findByObjectId(objectId);
    }

    /**
     * Находит запись истории по идентификатору.
     *
     * @param id идентификатор записи
     * @return запись истории
     */
    public Optional<HistoryContent> getHistoryById(UUID id) {
        return repository.findById(id);
    }

    public HistoryRepository getRepository() {
        return repository;
    }

    public HistoryConverter getConverter() {
        return converter;
    }

    public String getActor() {
        return actor;
    }
}
