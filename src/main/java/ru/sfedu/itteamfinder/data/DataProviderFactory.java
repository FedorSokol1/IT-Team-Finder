package ru.sfedu.itteamfinder.data;

import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.data.csv.DataProviderCsv;
import ru.sfedu.itteamfinder.data.jdbc.DataProviderJdbc;
import ru.sfedu.itteamfinder.data.jdbc.DatabasePlatform;
import ru.sfedu.itteamfinder.data.xml.DataProviderXml;
import ru.sfedu.itteamfinder.model.Identifiable;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Фабрика провайдеров данных: создаёт реализацию CRUD для выбранного типа хранилища.
 */
public final class DataProviderFactory {

    private DataProviderFactory() {
    }

    /**
     * Создаёт провайдер для указанной сущности и типа хранилища.
     *
     * @param storageType тип хранилища
     * @param entityClass класс сущности
     * @param config конфигурация приложения
     * @param <T> тип сущности
     * @return провайдер данных
     */
    public static <T extends Identifiable> IDataProvider<T> create(StorageType storageType,
                                                                   Class<T> entityClass,
                                                                   AppConfig config) {
        switch (storageType) {
            case CSV:
                Path csvDir = Paths.get(config.getString(Constants.STORAGE_CSV_DIR, Constants.DEFAULT_CSV_DIR));
                return new DataProviderCsv<>(entityClass, csvDir);
            case XML:
                Path xmlDir = Paths.get(config.getString(Constants.STORAGE_XML_DIR, Constants.DEFAULT_XML_DIR));
                return new DataProviderXml<>(entityClass, xmlDir);
            case JDBC:
                DatabasePlatform platform = DatabasePlatform.fromString(
                        config.getString(Constants.DB_PLATFORM, Constants.DEFAULT_DB_PLATFORM));
                return new DataProviderJdbc<>(
                        entityClass,
                        platform,
                        config.getString(Constants.DB_DRIVER, null),
                        config.getString(Constants.DB_URL, null),
                        config.getString(Constants.DB_USER, Constants.DEFAULT_DB_USER),
                        config.getString(Constants.DB_PASSWORD, Constants.DEFAULT_DB_PASSWORD));
            case MEMORY:
                return new InMemoryDataProvider<>(entityClass);
            default:
                throw new IllegalArgumentException("Неподдерживаемый тип хранилища: " + storageType);
        }
    }
}
