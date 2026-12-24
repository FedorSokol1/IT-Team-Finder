package ru.sfedu.itteamfinder.history;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Отказоустойчивая обёртка над репозиторием истории.
 * Пытается использовать основной репозиторий (MongoDB), а при его недоступности
 * однократно фиксирует предупреждение и переключается на резервное хранилище в памяти,
 * чтобы бизнес-операции приложения продолжали выполняться без ошибок.
 */
public class FallbackHistoryRepository implements HistoryRepository, AutoCloseable {

    private static final Logger LOG = LogManager.getLogger(FallbackHistoryRepository.class);

    private final HistoryRepository primary;
    private final HistoryRepository fallback;
    private boolean fallbackActive;

    public FallbackHistoryRepository(HistoryRepository primary, HistoryRepository fallback) {
        this.primary = primary;
        this.fallback = fallback == null ? new InMemoryHistoryRepository() : fallback;
    }

    private HistoryRepository active() {
        return fallbackActive ? fallback : primary;
    }

    private void activateFallback(String operation, RuntimeException ex) {
        if (!fallbackActive) {
            fallbackActive = true;
            LOG.warn("MongoDB недоступна ({}: {}). История изменений сохраняется в резервное хранилище в памяти",
                    operation, ex.getMessage());
        } else {
            LOG.debug("FallbackHistoryRepository: используется резервное хранилище ({})", operation);
        }
    }

    @Override
    public void save(HistoryContent content) {
        if (fallbackActive) {
            fallback.save(content);
            return;
        }
        try {
            primary.save(content);
        } catch (RuntimeException ex) {
            activateFallback("save", ex);
            fallback.save(content);
        }
    }

    @Override
    public Optional<HistoryContent> findById(UUID id) {
        if (fallbackActive) {
            return fallback.findById(id);
        }
        try {
            return primary.findById(id);
        } catch (RuntimeException ex) {
            activateFallback("findById", ex);
            return fallback.findById(id);
        }
    }

    @Override
    public List<HistoryContent> findAll() {
        if (fallbackActive) {
            return fallback.findAll();
        }
        try {
            return primary.findAll();
        } catch (RuntimeException ex) {
            activateFallback("findAll", ex);
            return fallback.findAll();
        }
    }

    @Override
    public List<HistoryContent> findByClassName(String className) {
        if (fallbackActive) {
            return fallback.findByClassName(className);
        }
        try {
            return primary.findByClassName(className);
        } catch (RuntimeException ex) {
            activateFallback("findByClassName", ex);
            return fallback.findByClassName(className);
        }
    }

    @Override
    public List<HistoryContent> findByActor(String actor) {
        if (fallbackActive) {
            return fallback.findByActor(actor);
        }
        try {
            return primary.findByActor(actor);
        } catch (RuntimeException ex) {
            activateFallback("findByActor", ex);
            return fallback.findByActor(actor);
        }
    }

    @Override
    public List<HistoryContent> findByStatus(HistoryStatus status) {
        if (fallbackActive) {
            return fallback.findByStatus(status);
        }
        try {
            return primary.findByStatus(status);
        } catch (RuntimeException ex) {
            activateFallback("findByStatus", ex);
            return fallback.findByStatus(status);
        }
    }

    @Override
    public List<HistoryContent> findByObjectId(UUID objectId) {
        if (fallbackActive) {
            return fallback.findByObjectId(objectId);
        }
        try {
            return primary.findByObjectId(objectId);
        } catch (RuntimeException ex) {
            activateFallback("findByObjectId", ex);
            return fallback.findByObjectId(objectId);
        }
    }

    @Override
    public long count() {
        return active().count();
    }

    @Override
    public void clear() {
        if (!fallbackActive) {
            try {
                primary.clear();
            } catch (RuntimeException ex) {
                activateFallback("clear", ex);
            }
        }
        fallback.clear();
    }

    public boolean isFallbackActive() {
        return fallbackActive;
    }

    @Override
    public void close() {
        if (primary instanceof AutoCloseable) {
            try {
                ((AutoCloseable) primary).close();
            } catch (Exception ex) {
                LOG.error("FallbackHistoryRepository: ошибка закрытия основного репозитория", ex);
            }
        }
    }
}
