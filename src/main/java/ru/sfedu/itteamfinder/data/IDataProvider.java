package ru.sfedu.itteamfinder.data;

import ru.sfedu.itteamfinder.model.Identifiable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Абстрактный интерфейс доступа к данным с операциями CRUD.
 *
 * @param <T> тип сущности
 */
public interface IDataProvider<T extends Identifiable> {

    /**
     * Инициализирует источник данных (создаёт каталоги, файлы, таблицы).
     */
    void initDataSource();

    /**
     * Сохраняет новую запись.
     *
     * @param record сущность
     * @return сохранённая сущность
     */
    T saveRecord(T record);

    /**
     * Возвращает запись по идентификатору.
     *
     * @param id идентификатор
     * @return найденная сущность или пустой Optional
     */
    Optional<T> getRecordById(UUID id);

    /**
     * Возвращает все записи источника.
     *
     * @return список сущностей
     */
    List<T> getAllRecords();

    /**
     * Обновляет существующую запись.
     *
     * @param record сущность с существующим идентификатором
     * @return обновлённая сущность
     */
    T updateRecord(T record);

    /**
     * Удаляет запись по идентификатору.
     *
     * @param id идентификатор
     * @return true, если запись была удалена
     */
    boolean deleteRecord(UUID id);

    /**
     * Удаляет запись по сущности.
     *
     * @param record сущность
     * @return true, если запись была удалена
     */
    default boolean deleteRecord(T record) {
        return record != null && deleteRecord(record.getId());
    }
}
