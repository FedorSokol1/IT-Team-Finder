package ru.sfedu.itteamfinder.history;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.exception.HistoryException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Преобразование объектов предметной области в JSON/Map и обратно
 * для сохранения снимков состояния в истории изменений.
 */
public class HistoryConverter {

    private static final Logger LOG = LogManager.getLogger(HistoryConverter.class);

    private final ObjectMapper mapper;

    public HistoryConverter() {
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    /**
     * Преобразует объект в карту «поле — значение».
     *
     * @param object объект предметной области или готовая карта
     * @return карта состояния объекта
     */
    public Map<String, Object> objectToMap(Object object) {
        if (object == null) {
            return new LinkedHashMap<>();
        }
        if (object instanceof Map<?, ?>) {
            Map<String, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) object).entrySet()) {
                copy.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return copy;
        }
        try {
            return mapper.convertValue(object, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception ex) {
            LOG.error("HistoryConverter: ошибка преобразования объекта в Map", ex);
            throw new HistoryException("Не удалось преобразовать объект в Map: " + ex.getMessage(), ex);
        }
    }

    /**
     * Преобразует объект в JSON-строку.
     *
     * @param object объект
     * @return JSON-представление
     */
    public String toJson(Object object) {
        try {
            return mapper.writeValueAsString(object);
        } catch (Exception ex) {
            LOG.error("HistoryConverter: ошибка преобразования объекта в JSON", ex);
            throw new HistoryException("Не удалось преобразовать объект в JSON: " + ex.getMessage(), ex);
        }
    }

    /**
     * Преобразует JSON-строку в объект заданного класса.
     *
     * @param json JSON-строка
     * @param clazz класс результата
     * @param <T> тип результата
     * @return восстановленный объект
     */
    public <T> T fromJson(String json, Class<T> clazz) {
        try {
            return mapper.readValue(json, clazz);
        } catch (Exception ex) {
            LOG.error("HistoryConverter: ошибка чтения JSON для класса {}", clazz.getSimpleName(), ex);
            throw new HistoryException("Не удалось прочитать JSON в объект " + clazz.getSimpleName()
                    + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Преобразует JSON-строку в карту.
     *
     * @param json JSON-строка
     * @return карта значений
     */
    public Map<String, Object> jsonToMap(String json) {
        try {
            return mapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception ex) {
            LOG.error("HistoryConverter: ошибка чтения JSON в Map", ex);
            throw new HistoryException("Не удалось прочитать JSON в Map: " + ex.getMessage(), ex);
        }
    }

    /**
     * Преобразует карту в объект заданного класса.
     *
     * @param map карта значений
     * @param clazz класс результата
     * @param <T> тип результата
     * @return объект
     */
    public <T> T mapToObject(Map<String, Object> map, Class<T> clazz) {
        try {
            return mapper.convertValue(map, clazz);
        } catch (Exception ex) {
            LOG.error("HistoryConverter: ошибка преобразования Map в {}", clazz.getSimpleName(), ex);
            throw new HistoryException("Не удалось преобразовать Map в объект " + clazz.getSimpleName()
                    + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Преобразует список карт в список объектов. Сигнатура соответствует
     * методическим указаниям лабораторной работы по истории изменений.
     *
     * @param map список карт
     * @param tClass класс элементов списка
     * @param <T> тип элементов
     * @return список объектов
     */
    public <T> List<T> jsonArrayToObjectList(List<Map<String, Object>> map, Class<T> tClass) {
        try {
            Collection<T> objects = mapper.convertValue(map,
                    mapper.getTypeFactory().constructCollectionType(ArrayList.class, tClass));
            return new ArrayList<>(objects);
        } catch (Exception ex) {
            LOG.error("HistoryConverter: ошибка преобразования списка карт в список {}",
                    tClass.getSimpleName(), ex);
            throw new HistoryException("Не удалось преобразовать список Map в объекты "
                    + tClass.getSimpleName() + ": " + ex.getMessage(), ex);
        }
    }
}
