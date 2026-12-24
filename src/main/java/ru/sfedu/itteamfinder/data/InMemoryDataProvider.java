package ru.sfedu.itteamfinder.data;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Identifiable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Хранилище в оперативной памяти. Используется для тестирования бизнес-логики
 * и CLI-команды с типом провайдера {@code memory}.
 *
 * @param <T> тип сущности
 */
public class InMemoryDataProvider<T extends Identifiable> implements IDataProvider<T> {

    private static final Logger LOG = LogManager.getLogger(InMemoryDataProvider.class);

    private final Class<T> entityClass;
    private final Map<UUID, T> storage = new LinkedHashMap<>();

    public InMemoryDataProvider(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    @Override
    public void initDataSource() {
        LOG.debug("InMemoryDataProvider[{}]: initDataSource", entityClass.getSimpleName());
    }

    @Override
    public synchronized T saveRecord(T record) {
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя сохранить запись без идентификатора");
        }
        if (storage.containsKey(record.getId())) {
            throw new DataAccessException("Запись с id=" + record.getId() + " уже существует");
        }
        storage.put(record.getId(), record);
        LOG.debug("InMemoryDataProvider[{}]: сохранена запись id={}", entityClass.getSimpleName(), record.getId());
        return record;
    }

    @Override
    public synchronized Optional<T> getRecordById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public synchronized List<T> getAllRecords() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public synchronized T updateRecord(T record) {
        if (record == null || record.getId() == null || !storage.containsKey(record.getId())) {
            throw new DataAccessException("Запись для обновления не найдена");
        }
        storage.put(record.getId(), record);
        LOG.debug("InMemoryDataProvider[{}]: обновлена запись id={}", entityClass.getSimpleName(), record.getId());
        return record;
    }

    @Override
    public synchronized boolean deleteRecord(UUID id) {
        boolean removed = storage.remove(id) != null;
        LOG.debug("InMemoryDataProvider[{}]: удаление id={}, результат={}",
                entityClass.getSimpleName(), id, removed);
        return removed;
    }

    public synchronized void clear() {
        storage.clear();
    }
}
