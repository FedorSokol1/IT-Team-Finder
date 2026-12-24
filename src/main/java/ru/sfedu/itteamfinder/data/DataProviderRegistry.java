package ru.sfedu.itteamfinder.data;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.EmployeeSkill;
import ru.sfedu.itteamfinder.model.Identifiable;
import ru.sfedu.itteamfinder.model.Project;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;
import ru.sfedu.itteamfinder.model.VacancySkill;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Реестр провайдеров всех сущностей предметной области для активного типа хранилища.
 */
public class DataProviderRegistry {

    private static final Logger LOG = LogManager.getLogger(DataProviderRegistry.class);

    /**
     * Перечень стержневых сущностей, для которых создаются CRUD-провайдеры.
     */
    public static final List<Class<? extends Identifiable>> ENTITY_CLASSES = Collections.unmodifiableList(Arrays.asList(
            Department.class,
            Recruiter.class,
            Skill.class,
            Employee.class,
            EmployeeSkill.class,
            Vacancy.class,
            VacancySkill.class,
            Application.class,
            Project.class,
            Assignment.class
    ));

    private final Map<Class<?>, IDataProvider<?>> providers = new LinkedHashMap<>();
    private final StorageType storageType;

    /**
     * Создаёт и инициализирует провайдеры для всех сущностей.
     *
     * @param config конфигурация приложения
     * @param storageType тип активного хранилища
     */
    public DataProviderRegistry(AppConfig config, StorageType storageType) {
        this.storageType = storageType;
        for (Class<? extends Identifiable> entityClass : ENTITY_CLASSES) {
            IDataProvider<?> provider = DataProviderFactory.create(storageType, entityClass, config);
            provider.initDataSource();
            providers.put(entityClass, provider);
        }
        LOG.info("DataProviderRegistry: инициализированы провайдеры для {} сущностей, хранилище={}",
                providers.size(), storageType);
    }

    /**
     * Возвращает типизированный провайдер для сущности.
     *
     * @param entityClass класс сущности
     * @param <T> тип сущности
     * @return провайдер данных
     */
    @SuppressWarnings("unchecked")
    public <T extends Identifiable> IDataProvider<T> get(Class<T> entityClass) {
        IDataProvider<?> provider = providers.get(entityClass);
        if (provider == null) {
            throw new DataAccessException("Провайдер для сущности не зарегистрирован: " + entityClass.getName());
        }
        return (IDataProvider<T>) provider;
    }

    public StorageType getStorageType() {
        return storageType;
    }
}
