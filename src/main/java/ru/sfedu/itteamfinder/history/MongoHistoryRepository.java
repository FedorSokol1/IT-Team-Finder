package ru.sfedu.itteamfinder.history;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;
import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.exception.HistoryException;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Репозиторий истории изменений, сохраняющий записи в MongoDB
 * через официальный синхронный драйвер.
 */
public class MongoHistoryRepository implements HistoryRepository, AutoCloseable {

    private static final Logger LOG = LogManager.getLogger(MongoHistoryRepository.class);

    private final MongoClient client;
    private final MongoCollection<Document> collection;
    private final HistoryConverter converter;

    /**
     * Создаёт репозиторий MongoDB.
     *
     * @param uri URI подключения, например mongodb://localhost:27017
     * @param databaseName имя базы данных
     * @param collectionName имя коллекции истории
     */
    public MongoHistoryRepository(String uri, String databaseName, String collectionName) {
        this(uri, databaseName, collectionName, new HistoryConverter());
    }

    /**
     * Создаёт репозиторий MongoDB с переданным конвертером.
     *
     * @param uri URI подключения
     * @param databaseName имя базы данных
     * @param collectionName имя коллекции истории
     * @param converter конвертер JSON
     */
    public MongoHistoryRepository(String uri, String databaseName, String collectionName,
                                  HistoryConverter converter) {
        String effectiveUri = uri == null || uri.trim().isEmpty() ? Constants.DEFAULT_MONGO_URI : uri;
        String effectiveDatabase = databaseName == null || databaseName.trim().isEmpty()
                ? Constants.DEFAULT_MONGO_DATABASE : databaseName;
        String effectiveCollection = collectionName == null || collectionName.trim().isEmpty()
                ? Constants.DEFAULT_MONGO_COLLECTION : collectionName;
        this.converter = converter == null ? new HistoryConverter() : converter;
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(effectiveUri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(1500, TimeUnit.MILLISECONDS))
                .applyToSocketSettings(builder -> builder
                        .connectTimeout(1500, TimeUnit.MILLISECONDS)
                        .readTimeout(3000, TimeUnit.MILLISECONDS))
                .build();
        this.client = MongoClients.create(settings);
        MongoDatabase database = client.getDatabase(effectiveDatabase);
        this.collection = database.getCollection(effectiveCollection);
        LOG.debug("MongoHistoryRepository: создан репозиторий {}.{} ({})",
                effectiveDatabase, effectiveCollection, effectiveUri);
    }

    @Override
    public void save(HistoryContent content) {
        try {
            collection.insertOne(toDocument(content));
            LOG.debug("MongoHistoryRepository: сохранена запись истории id={}, method={}",
                    content.getId(), content.getMethodName());
        } catch (Exception ex) {
            // Подробности доступны в файле журнала на уровне DEBUG;
            // FallbackHistoryRepository выводит одно предупреждение на уровне WARN.
            LOG.debug("MongoHistoryRepository: ошибка сохранения истории id={}", content.getId(), ex);
            throw new HistoryException("Не удалось сохранить запись истории в MongoDB", ex);
        }
    }

    @Override
    public Optional<HistoryContent> findById(UUID id) {
        try {
            Document document = collection.find(Filters.eq("_id", id.toString())).first();
            return document == null ? Optional.empty() : Optional.of(fromDocument(document));
        } catch (Exception ex) {
            LOG.debug("MongoHistoryRepository: ошибка поиска истории id={}", id, ex);
            throw new HistoryException("Не удалось прочитать запись истории из MongoDB", ex);
        }
    }

    @Override
    public List<HistoryContent> findAll() {
        return findWithFilter(new Document());
    }

    @Override
    public List<HistoryContent> findByClassName(String className) {
        return findWithFilter(Filters.eq("className", className));
    }

    @Override
    public List<HistoryContent> findByActor(String actor) {
        return findWithFilter(Filters.eq("actor", actor));
    }

    @Override
    public List<HistoryContent> findByStatus(HistoryStatus status) {
        return findWithFilter(Filters.eq("status", status.name()));
    }

    @Override
    public List<HistoryContent> findByObjectId(UUID objectId) {
        return findWithFilter(Filters.eq("object.id", objectId.toString()));
    }

    private List<HistoryContent> findWithFilter(org.bson.conversions.Bson filter) {
        try {
            List<HistoryContent> result = new ArrayList<>();
            for (Document document : collection.find(filter).sort(Sorts.descending("createdDate"))) {
                result.add(fromDocument(document));
            }
            return result;
        } catch (Exception ex) {
            LOG.debug("MongoHistoryRepository: ошибка чтения истории", ex);
            throw new HistoryException("Не удалось прочитать записи истории из MongoDB", ex);
        }
    }

    @Override
    public long count() {
        try {
            return collection.countDocuments();
        } catch (Exception ex) {
            LOG.debug("MongoHistoryRepository: ошибка подсчёта записей", ex);
            throw new HistoryException("Не удалось подсчитать записи истории в MongoDB", ex);
        }
    }

    @Override
    public void clear() {
        try {
            collection.deleteMany(new Document());
        } catch (Exception ex) {
            LOG.debug("MongoHistoryRepository: ошибка очистки коллекции", ex);
            throw new HistoryException("Не удалось очистить коллекцию истории MongoDB", ex);
        }
    }

    private Document toDocument(HistoryContent content) {
        Document objectDocument = Document.parse(converter.toJson(
                content.getObject() == null ? new LinkedHashMap<>() : content.getObject()));
        return new Document("_id", content.getId().toString())
                .append("className", content.getClassName())
                .append("createdDate", content.getCreatedDate() == null
                        ? null : content.getCreatedDate().toString())
                .append("actor", content.getActor())
                .append("methodName", content.getMethodName())
                .append("object", objectDocument)
                .append("status", content.getStatus() == null ? null : content.getStatus().name());
    }

    private HistoryContent fromDocument(Document document) {
        UUID id = UUID.fromString(document.getString("_id"));
        String createdDateRaw = document.getString("createdDate");
        LocalDateTime createdDate = createdDateRaw == null ? null : LocalDateTime.parse(createdDateRaw);
        Document objectDocument = document.get("object", Document.class);
        Map<String, Object> object = objectDocument == null
                ? new LinkedHashMap<>()
                : converter.jsonToMap(objectDocument.toJson());
        String statusRaw = document.getString("status");
        HistoryStatus status = statusRaw == null ? null : HistoryStatus.valueOf(statusRaw);
        return new HistoryContent(
                id,
                document.getString("className"),
                createdDate,
                document.getString("actor"),
                document.getString("methodName"),
                object,
                status
        );
    }

    @Override
    public void close() {
        try {
            client.close();
            LOG.debug("MongoHistoryRepository: MongoClient закрыт");
        } catch (Exception ex) {
            LOG.debug("MongoHistoryRepository: ошибка закрытия MongoClient", ex);
        }
    }
}
