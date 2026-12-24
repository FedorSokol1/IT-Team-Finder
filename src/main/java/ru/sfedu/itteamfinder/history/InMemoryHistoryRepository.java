package ru.sfedu.itteamfinder.history;

import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Хранилище истории изменений в памяти. Используется в модульных тестах
 * и при запуске CLI без подключения к MongoDB.
 */
public class InMemoryHistoryRepository implements HistoryRepository {

    private final List<HistoryContent> storage = new ArrayList<>();

    @Override
    public synchronized void save(HistoryContent content) {
        storage.add(content);
    }

    @Override
    public synchronized Optional<HistoryContent> findById(UUID id) {
        return storage.stream().filter(item -> item.getId().equals(id)).findFirst();
    }

    @Override
    public synchronized List<HistoryContent> findAll() {
        return storage.stream()
                .sorted(Comparator.comparing(HistoryContent::getCreatedDate).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public synchronized List<HistoryContent> findByClassName(String className) {
        return storage.stream()
                .filter(item -> className != null && className.equals(item.getClassName()))
                .sorted(Comparator.comparing(HistoryContent::getCreatedDate).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public synchronized List<HistoryContent> findByActor(String actor) {
        return storage.stream()
                .filter(item -> actor != null && actor.equals(item.getActor()))
                .sorted(Comparator.comparing(HistoryContent::getCreatedDate).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public synchronized List<HistoryContent> findByStatus(HistoryStatus status) {
        return storage.stream()
                .filter(item -> status != null && status == item.getStatus())
                .sorted(Comparator.comparing(HistoryContent::getCreatedDate).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public synchronized List<HistoryContent> findByObjectId(UUID objectId) {
        if (objectId == null) {
            return new ArrayList<>();
        }
        String id = objectId.toString();
        return storage.stream()
                .filter(item -> item.getObject() != null
                        && id.equals(String.valueOf(item.getObject().get("id"))))
                .sorted(Comparator.comparing(HistoryContent::getCreatedDate).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public synchronized long count() {
        return storage.size();
    }

    @Override
    public synchronized void clear() {
        storage.clear();
    }
}
