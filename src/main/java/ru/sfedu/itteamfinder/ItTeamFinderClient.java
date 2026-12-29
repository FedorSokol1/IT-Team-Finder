package ru.sfedu.itteamfinder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.api.ItTeamFinderService;
import ru.sfedu.itteamfinder.api.cli.CliMenu;
import ru.sfedu.itteamfinder.api.cli.CliRunner;
import ru.sfedu.itteamfinder.api.dto.ApplicationDetails;
import ru.sfedu.itteamfinder.api.dto.CandidateMatch;
import ru.sfedu.itteamfinder.api.dto.EmployeeProfile;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.config.ConfigUtils;
import ru.sfedu.itteamfinder.data.DataProviderRegistry;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.exception.ConfigurationException;
import ru.sfedu.itteamfinder.history.FallbackHistoryRepository;
import ru.sfedu.itteamfinder.history.HistoryRepository;
import ru.sfedu.itteamfinder.history.HistoryService;
import ru.sfedu.itteamfinder.history.InMemoryHistoryRepository;
import ru.sfedu.itteamfinder.history.MongoHistoryRepository;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.ApplicationStatus;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.EmployeeSkill;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;
import ru.sfedu.itteamfinder.model.Project;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;
import ru.sfedu.itteamfinder.model.VacancySkill;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Публичный API библиотеки IT Team Finder и точка входа CLI.
 * Методы клиента принимают только скалярные значения и идентификаторы;
 * возвращаемые сущности предметной области упакованы в {@link Optional}.
 */
public class ItTeamFinderClient implements AutoCloseable {

    private static final Logger LOG = LogManager.getLogger(ItTeamFinderClient.class);

    private final AppConfig config;
    private final StorageType storageType;
    private final DataProviderRegistry registry;
    private final HistoryService historyService;
    private final ItTeamFinderService service;
    private final HistoryRepository historyRepository;

    /**
     * Создаёт клиент с конфигурацией по умолчанию (системное свойство {@code config.path}
     * или файл {@code environment.properties}).
     */
    public ItTeamFinderClient() {
        this(ConfigUtils.loadDefault());
    }

    /**
     * Создаёт клиент с указанной конфигурацией.
     *
     * @param config конфигурация приложения
     */
    public ItTeamFinderClient(AppConfig config) {
        this(config, StorageType.fromString(config.getStorageType()));
    }

    /**
     * Создаёт клиент с указанной конфигурацией и типом хранилища.
     *
     * @param config конфигурация приложения
     * @param storageType тип активного хранилища
     */
    public ItTeamFinderClient(AppConfig config, StorageType storageType) {
        this(config, storageType, createHistoryRepository(config));
    }

    /**
     * Создаёт клиент с явно переданным репозиторием истории (удобно для тестов).
     *
     * @param config конфигурация приложения
     * @param storageType тип активного хранилища
     * @param historyRepository репозиторий истории
     */
    public ItTeamFinderClient(AppConfig config, StorageType storageType, HistoryRepository historyRepository) {
        LOG.debug("ItTeamFinderClient[0]: starting application.........");
        this.config = config;
        this.storageType = storageType;
        this.registry = new DataProviderRegistry(config, storageType);
        this.historyRepository = historyRepository == null
                ? new InMemoryHistoryRepository() : historyRepository;
        this.historyService = new HistoryService(this.historyRepository);
        this.service = new ItTeamFinderService(registry, historyService);
        LOG.info("ItTeamFinderClient: инициализирован, storageType={}, historyRepository={}",
                storageType, this.historyRepository.getClass().getSimpleName());
    }

    private static HistoryRepository createHistoryRepository(AppConfig config) {
        String historyType = config.getString(Constants.HISTORY_TYPE, Constants.DEFAULT_HISTORY_TYPE)
                .toLowerCase(Locale.ROOT);
        if ("memory".equals(historyType)) {
            return new InMemoryHistoryRepository();
        }
        if ("mongo".equals(historyType) || "mongodb".equals(historyType)) {
            MongoHistoryRepository mongo = new MongoHistoryRepository(
                    config.getString(Constants.MONGO_URI, Constants.DEFAULT_MONGO_URI),
                    config.getString(Constants.MONGO_DATABASE, Constants.DEFAULT_MONGO_DATABASE),
                    config.getString(Constants.MONGO_COLLECTION, Constants.DEFAULT_MONGO_COLLECTION));
            return new FallbackHistoryRepository(mongo, new InMemoryHistoryRepository());
        }
        throw new ConfigurationException("Неизвестный тип хранилища истории: " + historyType);
    }

    /**
     * Точка входа CLI.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        int exitCode;
        try {
            AppConfig config = ConfigUtils.loadDefault();
            if (args == null || args.length == 0) {
                exitCode = CliMenu.run(config);
            } else {
                exitCode = CliRunner.run(args, config);
            }
        } catch (RuntimeException ex) {
            LOG.error("Критическая ошибка запуска приложения: {}", ex.getMessage(), ex);
            exitCode = 1;
        }
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    /**
     * Выводит в журнал базовую информацию о системе (лабораторная работа по журналированию).
     */
    public void logBasicSystemInfo() {
        LOG.info("Launching the application...");
        LOG.info("Operating System: {} {}", System.getProperty("os.name"), System.getProperty("os.version"));
        LOG.info("JRE: {}", System.getProperty("java.version"));
        LOG.info("Java Launched From: {}", System.getProperty("java.home"));
        LOG.info("Class Path: {}", System.getProperty("java.class.path"));
        LOG.info("Library Path: {}", System.getProperty("java.library.path"));
        LOG.info("User Home Directory: {}", System.getProperty("user.home"));
        LOG.info("User Working Directory: {}", System.getProperty("user.dir"));
        LOG.info("Test INFO logging.");
    }

    /**
     * Возвращает конфигурацию приложения.
     *
     * @return конфигурация приложения
     */
    public AppConfig getConfig() {
        return config;
    }

    /**
     * Возвращает тип активного хранилища данных.
     *
     * @return тип активного хранилища
     */
    public StorageType getStorageType() {
        return storageType;
    }

    /**
     * Возвращает сервис истории изменений.
     *
     * @return сервис истории изменений
     */
    public HistoryService getHistoryService() {
        return historyService;
    }

    /**
     * Возвращает сервис бизнес-логики.
     *
     * @return результат операции
     */
    public ItTeamFinderService getService() {
        return service;
    }

    /**
     * Освобождает ресурсы клиента (закрывает подключение к хранилищу истории).
     */
    @Override
    public void close() {
        if (historyRepository instanceof AutoCloseable) {
            try {
                ((AutoCloseable) historyRepository).close();
            } catch (Exception ex) {
                LOG.error("ItTeamFinderClient: ошибка закрытия ресурсов истории", ex);
            }
        }
    }

    // ==================== Подразделения ====================

    /**
     * Создаёт подразделение.
     *
     * @param name название
     * @param description описание
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Department> createDepartment(String name, String description) {
        return service.createDepartment(name, description);
    }

    /**
     * Возвращает подразделение по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Department> getDepartmentById(UUID id) {
        return service.getDepartmentById(id);
    }

    /**
     * Возвращает все подразделения.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Department> getAllDepartments() {
        return service.getAllDepartments();
    }

    /**
     * Обновляет подразделение.
     *
     * @param id идентификатор
     * @param name название
     * @param description описание
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Department> updateDepartment(UUID id, String name, String description) {
        return service.updateDepartment(id, name, description);
    }

    /**
     * Удаляет подразделение.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteDepartment(UUID id) {
        return service.deleteDepartment(id);
    }

    // ==================== Рекрутеры ====================

    /**
     * Создаёт рекрутера.
     *
     * @param fullName ФИО
     * @param email адрес электронной почты
     * @param specialization специализация
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Recruiter> createRecruiter(String fullName, String email, String specialization) {
        return service.createRecruiter(fullName, email, specialization);
    }

    /**
     * Возвращает рекрутера по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Recruiter> getRecruiterById(UUID id) {
        return service.getRecruiterById(id);
    }

    /**
     * Возвращает все рекрутеров.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Recruiter> getAllRecruiters() {
        return service.getAllRecruiters();
    }

    /**
     * Обновляет рекрутера.
     *
     * @param id идентификатор
     * @param fullName ФИО
     * @param email адрес электронной почты
     * @param specialization специализация
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Recruiter> updateRecruiter(UUID id, String fullName, String email, String specialization) {
        return service.updateRecruiter(id, fullName, email, specialization);
    }

    /**
     * Удаляет рекрутера.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteRecruiter(UUID id) {
        return service.deleteRecruiter(id);
    }

    // ==================== Навыки ====================

    /**
     * Создаёт навык.
     *
     * @param name название
     * @param category категория навыка
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Skill> createSkill(String name, String category) {
        return service.createSkill(name, category);
    }

    /**
     * Возвращает навык по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Skill> getSkillById(UUID id) {
        return service.getSkillById(id);
    }

    /**
     * Возвращает все навыки.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Skill> getAllSkills() {
        return service.getAllSkills();
    }

    /**
     * Обновляет навык.
     *
     * @param id идентификатор
     * @param name название
     * @param category категория навыка
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Skill> updateSkill(UUID id, String name, String category) {
        return service.updateSkill(id, name, category);
    }

    /**
     * Удаляет навык.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteSkill(UUID id) {
        return service.deleteSkill(id);
    }

    // ==================== Сотрудники ====================

    /**
     * Создаёт сотрудника.
     *
     * @param fullName ФИО
     * @param email адрес электронной почты
     * @param position должность
     * @param experienceYears общий опыт работы, лет
     * @param departmentId идентификатор подразделения
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Employee> createEmployee(String fullName, String email, String position,
                                             int experienceYears, UUID departmentId) {
        return service.createEmployee(fullName, email, position, experienceYears, departmentId);
    }

    /**
     * Возвращает сотрудника по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Employee> getEmployeeById(UUID id) {
        return service.getEmployeeById(id);
    }

    /**
     * Возвращает все сотрудников.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Employee> getAllEmployees() {
        return service.getAllEmployees();
    }

    /**
     * Обновляет сотрудника.
     *
     * @param id идентификатор
     * @param fullName ФИО
     * @param email адрес электронной почты
     * @param position должность
     * @param experienceYears общий опыт работы, лет
     * @param departmentId идентификатор подразделения
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Employee> updateEmployee(UUID id, String fullName, String email, String position,
                                             int experienceYears, UUID departmentId) {
        return service.updateEmployee(id, fullName, email, position, experienceYears, departmentId);
    }

    /**
     * Удаляет сотрудника.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteEmployee(UUID id) {
        return service.deleteEmployee(id);
    }

    /**
     * Возвращает список всех специалистов (вариант использования «Просмотр специалистов»).
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Employee> viewSpecialists() {
        return service.viewSpecialists();
    }

    /**
     * Возвращает карточку специалиста с подразделением и перечнем навыков.
     *
     * @param employeeId идентификатор сотрудника
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<EmployeeProfile> viewSpecialistProfile(UUID employeeId) {
        return service.viewSpecialistProfile(employeeId);
    }

    /**
     * Сортирует специалистов по заданному полю (вариант использования «Сортировка специалистов»).
     *
     * @param field поле сортировки (fullName, position, experienceYears)
     * @param ascending направление сортировки (true — по возрастанию)
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Employee> sortSpecialists(String field, boolean ascending) {
        return service.sortSpecialists(field, ascending);
    }

    /**
     * Фильтрует специалистов по должности, опыту и подразделению (вариант использования «Фильтрация специалистов»).
     *
     * @param position должность
     * @param minExperience минимальный опыт работы (может быть null)
     * @param departmentId идентификатор подразделения
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Employee> filterSpecialists(String position, Integer minExperience, UUID departmentId) {
        return service.filterSpecialists(position, minExperience, departmentId);
    }

    /**
     * Выполняет поиск специалистов по части ФИО, должности, опыту и навыку (вариант использования «Поиск специалистов»).
     *
     * @param namePart часть ФИО (может быть null)
     * @param position должность
     * @param minExperience минимальный опыт работы (может быть null)
     * @param skillId идентификатор навыка
     * @param minLevel минимальный требуемый уровень навыка (может быть null)
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Employee> searchSpecialists(String namePart, String position, Integer minExperience,
                                            UUID skillId, Integer minLevel) {
        return service.searchSpecialists(namePart, position, minExperience, skillId, minLevel);
    }

    /**
     * Возвращает специалистов, полностью соответствующих всем требованиям вакансии.
     *
     * @param vacancyId идентификатор вакансии
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<Employee> searchByVacancyRequirements(UUID vacancyId) {
        return service.searchByVacancyRequirements(vacancyId);
    }

    /**
     * Подбирает кандидатов на вакансию с объяснимой оценкой соответствия (вариант использования «Подбор кандидатов»).
     *
     * @param vacancyId идентификатор вакансии
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<CandidateMatch> selectCandidates(UUID vacancyId) {
        return service.selectCandidates(vacancyId);
    }

    // ==================== Навыки сотрудников ====================

    /**
     * Добавляет специалисту навык с указанием уровня владения и опыта.
     *
     * @param employeeId идентификатор сотрудника
     * @param skillId идентификатор навыка
     * @param proficiencyLevel уровень владения навыком (1–5)
     * @param experienceMonths опыт владения навыком, месяцев
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<EmployeeSkill> addEmployeeSkill(UUID employeeId, UUID skillId,
                                                    int proficiencyLevel, int experienceMonths) {
        return service.addEmployeeSkill(employeeId, skillId, proficiencyLevel, experienceMonths);
    }

    /**
     * Возвращает связь «сотрудник — навык» по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<EmployeeSkill> getEmployeeSkillById(UUID id) {
        return service.getEmployeeSkillById(id);
    }

    /**
     * Возвращает связи «сотрудник — навык» для указанного сотрудника.
     *
     * @param employeeId идентификатор сотрудника
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<EmployeeSkill> getEmployeeSkillsByEmployee(UUID employeeId) {
        return service.getEmployeeSkillsByEmployee(employeeId);
    }

    /**
     * Возвращает все связи «сотрудник — навык».
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<EmployeeSkill> getAllEmployeeSkills() {
        return service.getAllEmployeeSkills();
    }

    /**
     * Обновляет связь «сотрудник — навык».
     *
     * @param id идентификатор
     * @param proficiencyLevel уровень владения навыком (1–5)
     * @param experienceMonths опыт владения навыком, месяцев
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<EmployeeSkill> updateEmployeeSkill(UUID id, int proficiencyLevel, int experienceMonths) {
        return service.updateEmployeeSkill(id, proficiencyLevel, experienceMonths);
    }

    /**
     * Удаляет связь «сотрудник — навык».
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteEmployeeSkill(UUID id) {
        return service.deleteEmployeeSkill(id);
    }

    // ==================== Вакансии ====================

    /**
     * Создаёт вакансию.
     *
     * @param title название вакансии
     * @param description описание
     * @param recruiterId идентификатор рекрутера
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Vacancy> createVacancy(String title, String description, UUID recruiterId) {
        return service.createVacancy(title, description, recruiterId);
    }

    /**
     * Возвращает вакансию по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Vacancy> getVacancyById(UUID id) {
        return service.getVacancyById(id);
    }

    /**
     * Возвращает все вакансии.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Vacancy> getAllVacancies() {
        return service.getAllVacancies();
    }

    /**
     * Обновляет вакансию.
     *
     * @param id идентификатор
     * @param title название вакансии
     * @param description описание
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Vacancy> updateVacancy(UUID id, String title, String description) {
        return service.updateVacancy(id, title, description);
    }

    /**
     * Выполняет операцию closeVacancy.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Vacancy> closeVacancy(UUID id) {
        return service.closeVacancy(id);
    }

    /**
     * Удаляет вакансию.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteVacancy(UUID id) {
        return service.deleteVacancy(id);
    }

    /**
     * Добавляет требование к навыку для открытой вакансии.
     *
     * @param vacancyId идентификатор вакансии
     * @param skillId идентификатор навыка
     * @param requiredLevel требуемый уровень навыка (1–5)
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<VacancySkill> addVacancyRequirement(UUID vacancyId, UUID skillId, int requiredLevel) {
        return service.addVacancyRequirement(vacancyId, skillId, requiredLevel);
    }

    /**
     * Возвращает требование вакансии по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<VacancySkill> getVacancyRequirementById(UUID id) {
        return service.getVacancyRequirementById(id);
    }

    /**
     * Возвращает требования указанной вакансии.
     *
     * @param vacancyId идентификатор вакансии
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<VacancySkill> getVacancyRequirements(UUID vacancyId) {
        return service.getVacancyRequirements(vacancyId);
    }

    /**
     * Возвращает все требования вакансий.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<VacancySkill> getAllVacancyRequirements() {
        return service.getAllVacancyRequirements();
    }

    /**
     * Обновляет требование вакансии.
     *
     * @param id идентификатор
     * @param requiredLevel требуемый уровень навыка (1–5)
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<VacancySkill> updateVacancyRequirement(UUID id, int requiredLevel) {
        return service.updateVacancyRequirement(id, requiredLevel);
    }

    /**
     * Удаляет требование вакансии.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteVacancyRequirement(UUID id) {
        return service.deleteVacancyRequirement(id);
    }

    // ==================== Отклики ====================

    /**
     * Создаёт отклик.
     *
     * @param vacancyId идентификатор вакансии
     * @param employeeId идентификатор сотрудника
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Application> createApplication(UUID vacancyId, UUID employeeId) {
        return service.createApplication(vacancyId, employeeId);
    }

    /**
     * Возвращает отклик по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Application> getApplicationById(UUID id) {
        return service.getApplicationById(id);
    }

    /**
     * Возвращает все отклики.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Application> getAllApplications() {
        return service.getAllApplications();
    }

    /**
     * Возвращает список всех откликов (вариант использования «Просмотр откликов»).
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Application> viewApplications() {
        return service.viewApplications();
    }

    /**
     * Возвращает отклики с указанным статусом (вариант использования «Фильтрация откликов по статусу»).
     *
     * @param status новый статус
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Application> viewApplicationsByStatus(ApplicationStatus status) {
        return service.viewApplicationsByStatus(status);
    }

    /**
     * Возвращает детальную информацию об отклике (вариант использования «Просмотр деталей отклика»).
     *
     * @param applicationId идентификатор отклика
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<ApplicationDetails> viewApplicationDetails(UUID applicationId) {
        return service.viewApplicationDetails(applicationId);
    }

    /**
     * Возвращает отклики на указанную вакансию.
     *
     * @param vacancyId идентификатор вакансии
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<Application> getApplicationsByVacancy(UUID vacancyId) {
        return service.getApplicationsByVacancy(vacancyId);
    }

    /**
     * Изменяет статус отклика с проверкой допустимости перехода.
     *
     * @param id идентификатор
     * @param status новый статус
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Application> updateApplicationStatus(UUID id, ApplicationStatus status) {
        return service.updateApplicationStatus(id, status);
    }

    /**
     * Удаляет отклик.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteApplication(UUID id) {
        return service.deleteApplication(id);
    }

    // ==================== Проекты ====================

    /**
     * Создаёт проект.
     *
     * @param name название
     * @param description описание
     * @param startDate дата начала
     * @param endDate дата окончания
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Project> createProject(String name, String description,
                                           LocalDate startDate, LocalDate endDate) {
        return service.createProject(name, description, startDate, endDate);
    }

    /**
     * Возвращает проект по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Project> getProjectById(UUID id) {
        return service.getProjectById(id);
    }

    /**
     * Возвращает все проекты.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Project> getAllProjects() {
        return service.getAllProjects();
    }

    /**
     * Обновляет проект.
     *
     * @param id идентификатор
     * @param name название
     * @param description описание
     * @param startDate дата начала
     * @param endDate дата окончания
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Project> updateProject(UUID id, String name, String description,
                                           LocalDate startDate, LocalDate endDate) {
        return service.updateProject(id, name, description, startDate, endDate);
    }

    /**
     * Удаляет проект.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteProject(UUID id) {
        return service.deleteProject(id);
    }

    // ==================== Назначения ====================

    /**
     * Назначает сотрудника на проект с указанием роли и периода участия (вариант использования «Формирование проектной команды»).
     *
     * @param projectId идентификатор проекта
     * @param employeeId идентификатор сотрудника
     * @param role роль в команде
     * @param startDate дата начала
     * @param endDate дата окончания
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Assignment> assignEmployeeToProject(UUID projectId, UUID employeeId, String role,
                                                        LocalDate startDate, LocalDate endDate) {
        return service.assignEmployeeToProject(projectId, employeeId, role, startDate, endDate);
    }

    /**
     * Возвращает назначение сотрудника на проект по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<Assignment> getAssignmentById(UUID id) {
        return service.getAssignmentById(id);
    }

    /**
     * Возвращает все назначения сотрудников на проекты.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<Assignment> getAllAssignments() {
        return service.getAllAssignments();
    }

    /**
     * Возвращает состав команды проекта (назначения сотрудников на проект).
     *
     * @param projectId идентификатор проекта
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<Assignment> getAssignmentsByProject(UUID projectId) {
        return service.getAssignmentsByProject(projectId);
    }

    /**
     * Возвращает назначения указанного сотрудника на проекты.
     *
     * @param employeeId идентификатор сотрудника
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public List<Assignment> getAssignmentsByEmployee(UUID employeeId) {
        return service.getAssignmentsByEmployee(employeeId);
    }

    /**
     * Обновляет назначение сотрудника на проект.
     *
     * @param id идентификатор
     * @param role роль в команде
     * @param startDate дата начала
     * @param endDate дата окончания
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public Optional<Assignment> updateAssignment(UUID id, String role,
                                                 LocalDate startDate, LocalDate endDate) {
        return service.updateAssignment(id, role, startDate, endDate);
    }

    /**
     * Удаляет назначение сотрудника на проект.
     *
     * @param id идентификатор
     * @return true при успешном выполнении
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию или нарушено бизнес-правило
     * @throws ru.sfedu.itteamfinder.exception.EntityNotFoundException если сущность не найдена
     */
    public boolean deleteAssignment(UUID id) {
        return service.deleteAssignment(id);
    }

    // ==================== Файлы и история ====================

    /**
     * Загружает файл и возвращает количество прочитанных байт (демонстрация try-catch-finally).
     *
     * @param fileName путь к файлу
     * @return количество прочитанных байт
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.DataAccessException если файл не удалось прочитать
     */
    public long uploadFile(String fileName) {
        return service.uploadFile(fileName);
    }

    /**
     * Читает текстовый файл и проверяет количество строк и наличие обязательной подстроки.
     *
     * @param fileName путь к файлу
     * @param expectedLines ожидаемое количество строк (-1 — не проверять)
     * @param requiredSubstring обязательная подстрока (null — не проверять)
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     * @throws ru.sfedu.itteamfinder.exception.DataAccessException если файл не удалось прочитать
     */
    public List<String> loadTextFile(String fileName, int expectedLines, String requiredSubstring) {
        return service.loadTextFile(fileName, expectedLines, requiredSubstring);
    }

    /**
     * Возвращает все записи истории изменений.
     *
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<HistoryContent> getAllHistory() {
        return service.getAllHistory();
    }

    /**
     * Возвращает записи истории по простому имени класса сущности.
     *
     * @param className простое имя класса сущности
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<HistoryContent> getHistoryByClassName(String className) {
        return service.getHistoryByClassName(className);
    }

    /**
     * Возвращает записи истории для объекта с указанным идентификатором.
     *
     * @param objectId идентификатор объекта
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<HistoryContent> getHistoryForObject(UUID objectId) {
        return service.getHistoryForObject(objectId);
    }

    /**
     * Возвращает записи истории с указанным статусом операции.
     *
     * @param status новый статус
     * @return список объектов
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public List<HistoryContent> getHistoryByStatus(HistoryStatus status) {
        return service.getHistoryByStatus(status);
    }

    /**
     * Возвращает запись истории по идентификатору.
     *
     * @param id идентификатор
     * @return найденная или изменённая сущность в Optional
     * @throws ru.sfedu.itteamfinder.exception.ValidationException если параметры не прошли валидацию
     */
    public Optional<HistoryContent> getHistoryById(UUID id) {
        return service.getHistoryById(id);
    }
}
