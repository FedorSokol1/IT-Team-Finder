package ru.sfedu.itteamfinder.data.csv;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.ICSVWriter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.data.EntityMetadata;
import ru.sfedu.itteamfinder.data.FieldValueConverter;
import ru.sfedu.itteamfinder.data.IDataProvider;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Identifiable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Обобщённая реализация CRUD для CSV-файлов (библиотека OpenCSV).
 * Для каждой сущности используется отдельный файл {@code <Entity>.csv}.
 *
 * @param <T> тип сущности
 */
public class DataProviderCsv<T extends Identifiable> implements IDataProvider<T> {

    private static final Logger LOG = LogManager.getLogger(DataProviderCsv.class);

    private final Class<T> entityClass;
    private final EntityMetadata<T> metadata;
    private final Path directory;
    private final Path file;
    private boolean initialized;

    public DataProviderCsv(Class<T> entityClass, Path directory) {
        this.entityClass = entityClass;
        this.metadata = EntityMetadata.of(entityClass);
        this.directory = directory;
        this.file = directory.resolve(entityClass.getSimpleName() + ".csv");
    }

    @Override
    public synchronized void initDataSource() {
        try {
            Files.createDirectories(directory);
            if (!Files.exists(file) || Files.size(file) == 0L) {
                writeRows(new ArrayList<>());
            }
            initialized = true;
            LOG.debug("DataProviderCsv[{}]: источник инициализирован: {}",
                    entityClass.getSimpleName(), file.toAbsolutePath());
        } catch (IOException ex) {
            LOG.error("DataProviderCsv[{}]: ошибка инициализации файла {}",
                    entityClass.getSimpleName(), file, ex);
            throw new DataAccessException("Не удалось инициализировать CSV-файл: " + file, ex);
        }
    }

    private void ensureInitialized() {
        if (!initialized) {
            initDataSource();
        }
    }

    @Override
    public synchronized T saveRecord(T record) {
        ensureInitialized();
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя сохранить запись без идентификатора");
        }
        List<T> records = readRows();
        boolean exists = records.stream().anyMatch(item -> record.getId().equals(item.getId()));
        if (exists) {
            throw new DataAccessException("Запись с id=" + record.getId() + " уже существует в " + file);
        }
        records.add(record);
        writeRows(records);
        LOG.debug("DataProviderCsv[{}]: сохранена запись id={}", entityClass.getSimpleName(), record.getId());
        return record;
    }

    @Override
    public synchronized Optional<T> getRecordById(UUID id) {
        ensureInitialized();
        return readRows().stream().filter(item -> item.getId().equals(id)).findFirst();
    }

    @Override
    public synchronized List<T> getAllRecords() {
        ensureInitialized();
        return readRows();
    }

    @Override
    public synchronized T updateRecord(T record) {
        ensureInitialized();
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя обновить запись без идентификатора");
        }
        List<T> records = readRows();
        boolean replaced = false;
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).getId().equals(record.getId())) {
                records.set(i, record);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            throw new DataAccessException("Запись с id=" + record.getId() + " не найдена в " + file);
        }
        writeRows(records);
        LOG.debug("DataProviderCsv[{}]: обновлена запись id={}", entityClass.getSimpleName(), record.getId());
        return record;
    }

    @Override
    public synchronized boolean deleteRecord(UUID id) {
        ensureInitialized();
        List<T> records = readRows();
        boolean removed = records.removeIf(item -> item.getId().equals(id));
        if (removed) {
            writeRows(records);
        }
        LOG.debug("DataProviderCsv[{}]: удаление id={}, результат={}", entityClass.getSimpleName(), id, removed);
        return removed;
    }

    private List<T> readRows() {
        List<T> result = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVReader csvReader = new CSVReaderBuilder(reader).build()) {
            String[] header = csvReader.readNext();
            if (header == null || header.length == 0) {
                return result;
            }
            if (header[0].startsWith("\uFEFF")) {
                header[0] = header[0].substring(1);
            }
            Map<String, Integer> columnIndexes = validateHeader(header);
            String[] row;
            int line = 1;
            while ((row = csvReader.readNext()) != null) {
                line++;
                if (isEmptyRow(row)) {
                    continue;
                }
                if (row.length != header.length) {
                    throw new DataAccessException("Повреждённая CSV-строка " + line + " в файле " + file
                            + ": ожидалось " + header.length + " столбцов, получено " + row.length);
                }
                result.add(fromRow(row, columnIndexes));
            }
            return result;
        } catch (DataAccessException ex) {
            throw ex;
        } catch (Exception ex) {
            LOG.error("DataProviderCsv[{}]: ошибка чтения файла {}", entityClass.getSimpleName(), file, ex);
            throw new DataAccessException("Не удалось прочитать CSV-файл: " + file, ex);
        }
    }

    private Map<String, Integer> validateHeader(String[] header) {
        Map<String, Integer> indexes = new LinkedHashMap<>();
        for (int i = 0; i < header.length; i++) {
            indexes.put(header[i].trim(), i);
        }
        for (Field field : metadata.getFields()) {
            if (!indexes.containsKey(field.getName())) {
                throw new DataAccessException("В CSV-файле " + file + " отсутствует обязательный столбец '"
                        + field.getName() + "'");
            }
        }
        return indexes;
    }

    private boolean isEmptyRow(String[] row) {
        for (String value : row) {
            if (value != null && !value.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private T fromRow(String[] row, Map<String, Integer> columnIndexes) {
        T entity = metadata.newInstance();
        for (Field field : metadata.getFields()) {
            int index = columnIndexes.get(field.getName());
            Object value = FieldValueConverter.fromText(row[index], field.getType(), field.getName());
            metadata.setValue(entity, field, value);
        }
        return entity;
    }

    private String[] toRow(T record) {
        List<Field> fields = metadata.getFields();
        String[] row = new String[fields.size()];
        for (int i = 0; i < fields.size(); i++) {
            Object value = metadata.getValue(record, fields.get(i));
            row[i] = FieldValueConverter.toText(value);
        }
        return row;
    }

    private void writeRows(List<T> records) {
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
             ICSVWriter csvWriter = new CSVWriterBuilder(writer).withLineEnd("\n").build()) {
            String[] header = new String[metadata.getFields().size()];
            for (int i = 0; i < header.length; i++) {
                header[i] = metadata.getFields().get(i).getName();
            }
            csvWriter.writeNext(header, false);
            for (T record : records) {
                csvWriter.writeNext(toRow(record), false);
            }
        } catch (IOException ex) {
            LOG.error("DataProviderCsv[{}]: ошибка записи файла {}", entityClass.getSimpleName(), file, ex);
            throw new DataAccessException("Не удалось записать CSV-файл: " + file, ex);
        }
    }

    public Path getFile() {
        return file;
    }
}
