package ru.sfedu.itteamfinder.api;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.api.dto.ApplicationDetails;
import ru.sfedu.itteamfinder.api.dto.CandidateMatch;
import ru.sfedu.itteamfinder.api.dto.EmployeeProfile;
import ru.sfedu.itteamfinder.api.dto.SkillLevelView;
import ru.sfedu.itteamfinder.data.DataProviderRegistry;
import ru.sfedu.itteamfinder.data.IDataProvider;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.exception.EntityNotFoundException;
import ru.sfedu.itteamfinder.exception.ValidationException;
import ru.sfedu.itteamfinder.history.HistoryService;
import ru.sfedu.itteamfinder.model.Application;
import ru.sfedu.itteamfinder.model.ApplicationStatus;
import ru.sfedu.itteamfinder.model.Assignment;
import ru.sfedu.itteamfinder.model.Department;
import ru.sfedu.itteamfinder.model.Employee;
import ru.sfedu.itteamfinder.model.EmployeeSkill;
import ru.sfedu.itteamfinder.model.HistoryContent;
import ru.sfedu.itteamfinder.model.HistoryStatus;
import ru.sfedu.itteamfinder.model.Identifiable;
import ru.sfedu.itteamfinder.model.Project;
import ru.sfedu.itteamfinder.model.Recruiter;
import ru.sfedu.itteamfinder.model.Skill;
import ru.sfedu.itteamfinder.model.Vacancy;
import ru.sfedu.itteamfinder.model.VacancySkill;
import ru.sfedu.itteamfinder.model.VacancyStatus;
import ru.sfedu.itteamfinder.validation.Validator;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Бизнес-логика библиотеки IT Team Finder: CRUD-операции над сущностями,
 * поиск и сортировка специалистов, подбор кандидатов, работа с вакансиями,
 * откликами, проектами и назначениями, а также ведение истории изменений.
 */
public class ItTeamFinderService {

    private static final Logger LOG = LogManager.getLogger(ItTeamFinderService.class);

    private final DataProviderRegistry registry;
    private final HistoryService historyService;

    /**
     * Создаёт сервис бизнес-логики.
     *
     * @param registry реестр провайдеров данных
     * @param historyService сервис истории изменений
     */
    public ItTeamFinderService(DataProviderRegistry registry, HistoryService historyService) {
        this.registry = registry;
        this.historyService = historyService;
    }

    private <T extends Identifiable> IDataProvider<T> provider(Class<T> entityClass) {
        return registry.get(entityClass);
    }

    public DataProviderRegistry getRegistry() {
        return registry;
    }

    public HistoryService getHistoryService() {
        return historyService;
    }

    private <T extends Identifiable> T requireExisting(Class<T> entityClass, UUID id, String description) {
        Validator.requireId(id, description + ".id");
        return provider(entityClass).getRecordById(id)
                .orElseThrow(() -> new EntityNotFoundException(description + " с id=" + id + " не найден(а)"));
    }

    private Map<String, Object> context(Object... keyValues) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            result.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return result;
    }

    private UUID extractContextId(Map<String, Object> context) {
        if (context == null) {
            return null;
        }
        Object value = context.get("id");
        if (value instanceof UUID) {
            return (UUID) value;
        }
        if (value instanceof String) {
            try {
                return UUID.fromString((String) value);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private <R> R tracked(String methodName, Class<?> entityClass, Map<String, Object> context,
                          Supplier<R> action) {
        try {
            R result = action.get();
            Object payload = result;
            if (result instanceof Optional<?>) {
                Optional<?> optionalResult = (Optional<?>) result;
                payload = optionalResult.isPresent() ? optionalResult.get() : context;
            }
            historyService.record(methodName, entityClass.getSimpleName(), payload, HistoryStatus.SUCCESS);
            LOG.debug("{}: операция выполнена успешно", methodName);
            return result;
        } catch (RuntimeException ex) {
            historyService.recordFailure(methodName, entityClass.getSimpleName(),
                    extractContextId(context), context, ex);
            LOG.error("{}: ошибка выполнения операции — {}", methodName, ex.getMessage(), ex);
            throw ex;
        }
    }

    private static String clean(String value) {
        return value == null ? null : value.trim();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    // ==================== Подразделения ====================

    /**
     * Создаёт подразделение.
     *
     * @param name название подразделения
     * @param description описание подразделения
     * @return созданное подразделение
     */
    public Optional<Department> createDepartment(String name, String description) {
        Map<String, Object> ctx = context("name", name);
        return tracked("createDepartment", Department.class, ctx, () -> {
            Validator.requireNonBlank(name, "name");
            Validator.requireNonBlank(description, "description");
            Department department = new Department(UUID.randomUUID(), clean(name), clean(description));
            provider(Department.class).saveRecord(department);
            LOG.info("Создано подразделение: {}", department);
            return Optional.of(department);
        });
    }

    /**
     * Возвращает подразделение по идентификатору.
     *
     * @param id идентификатор
     * @return подразделение или пустой Optional
     */
    public Optional<Department> getDepartmentById(UUID id) {
        Validator.requireId(id, "department.id");
        return provider(Department.class).getRecordById(id);
    }

    /**
     * Возвращает все подразделения.
     *
     * @return список подразделений
     */
    public List<Department> getAllDepartments() {
        return provider(Department.class).getAllRecords().stream()
                .sorted(Comparator.comparing(d -> safe(d.getName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Обновляет подразделение.
     *
     * @param id идентификатор
     * @param name новое название
     * @param description новое описание
     * @return обновлённое подразделение
     */
    public Optional<Department> updateDepartment(UUID id, String name, String description) {
        Map<String, Object> ctx = context("id", id, "name", name);
        return tracked("updateDepartment", Department.class, ctx, () -> {
            Validator.requireId(id, "department.id");
            Validator.requireNonBlank(name, "name");
            Validator.requireNonBlank(description, "description");
            Department existing = requireExisting(Department.class, id, "Подразделение");
            existing.setName(clean(name));
            existing.setDescription(clean(description));
            provider(Department.class).updateRecord(existing);
            LOG.info("Обновлено подразделение: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет подразделение, если в нём нет сотрудников.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteDepartment(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteDepartment", Department.class, ctx, () -> {
            Department existing = requireExisting(Department.class, id, "Подразделение");
            boolean hasEmployees = provider(Employee.class).getAllRecords().stream()
                    .anyMatch(employee -> id.equals(employee.getDepartmentId()));
            if (hasEmployees) {
                throw new ValidationException("Нельзя удалить подразделение: в нём есть сотрудники");
            }
            if (!provider(Department.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить подразделение с id=" + id);
            }
            LOG.info("Удалено подразделение: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Рекрутеры ====================

    /**
     * Создаёт рекрутера.
     *
     * @param fullName ФИО
     * @param email email
     * @param specialization специализация
     * @return созданный рекрутер
     */
    public Optional<Recruiter> createRecruiter(String fullName, String email, String specialization) {
        Map<String, Object> ctx = context("fullName", fullName, "email", email);
        return tracked("createRecruiter", Recruiter.class, ctx, () -> {
            Validator.requireNonBlank(fullName, "fullName");
            Validator.requireEmail(email);
            Validator.requireNonBlank(specialization, "specialization");
            Recruiter recruiter = new Recruiter(UUID.randomUUID(), clean(fullName), clean(email),
                    clean(specialization));
            provider(Recruiter.class).saveRecord(recruiter);
            LOG.info("Создан рекрутер: {}", recruiter);
            return Optional.of(recruiter);
        });
    }

    /**
     * Возвращает рекрутера по идентификатору.
     *
     * @param id идентификатор
     * @return рекрутер или пустой Optional
     */
    public Optional<Recruiter> getRecruiterById(UUID id) {
        Validator.requireId(id, "recruiter.id");
        return provider(Recruiter.class).getRecordById(id);
    }

    /**
     * Возвращает всех рекрутеров.
     *
     * @return список рекрутеров
     */
    public List<Recruiter> getAllRecruiters() {
        return provider(Recruiter.class).getAllRecords().stream()
                .sorted(Comparator.comparing(r -> safe(r.getFullName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Обновляет данные рекрутера.
     *
     * @param id идентификатор
     * @param fullName ФИО
     * @param email email
     * @param specialization специализация
     * @return обновлённый рекрутер
     */
    public Optional<Recruiter> updateRecruiter(UUID id, String fullName, String email, String specialization) {
        Map<String, Object> ctx = context("id", id, "fullName", fullName);
        return tracked("updateRecruiter", Recruiter.class, ctx, () -> {
            Validator.requireId(id, "recruiter.id");
            Validator.requireNonBlank(fullName, "fullName");
            Validator.requireEmail(email);
            Validator.requireNonBlank(specialization, "specialization");
            Recruiter existing = requireExisting(Recruiter.class, id, "Рекрутер");
            existing.setFullName(clean(fullName));
            existing.setEmail(clean(email));
            existing.setSpecialization(clean(specialization));
            provider(Recruiter.class).updateRecord(existing);
            LOG.info("Обновлён рекрутер: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет рекрутера, если за ним не закреплены вакансии.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteRecruiter(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteRecruiter", Recruiter.class, ctx, () -> {
            Recruiter existing = requireExisting(Recruiter.class, id, "Рекрутер");
            boolean hasVacancies = provider(Vacancy.class).getAllRecords().stream()
                    .anyMatch(vacancy -> id.equals(vacancy.getRecruiterId()));
            if (hasVacancies) {
                throw new ValidationException("Нельзя удалить рекрутера: за ним закреплены вакансии");
            }
            if (!provider(Recruiter.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить рекрутера с id=" + id);
            }
            LOG.info("Удалён рекрутер: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Навыки ====================

    /**
     * Создаёт навык.
     *
     * @param name название навыка
     * @param category категория навыка
     * @return созданный навык
     */
    public Optional<Skill> createSkill(String name, String category) {
        Map<String, Object> ctx = context("name", name, "category", category);
        return tracked("createSkill", Skill.class, ctx, () -> {
            Validator.requireNonBlank(name, "name");
            Validator.requireNonBlank(category, "category");
            String normalizedName = clean(name);
            boolean duplicate = provider(Skill.class).getAllRecords().stream()
                    .anyMatch(skill -> skill.getName() != null
                            && skill.getName().equalsIgnoreCase(normalizedName));
            if (duplicate) {
                throw new ValidationException("Навык с названием '" + normalizedName + "' уже существует");
            }
            Skill skill = new Skill(UUID.randomUUID(), normalizedName, clean(category));
            provider(Skill.class).saveRecord(skill);
            LOG.info("Создан навык: {}", skill);
            return Optional.of(skill);
        });
    }

    /**
     * Возвращает навык по идентификатору.
     *
     * @param id идентификатор
     * @return навык или пустой Optional
     */
    public Optional<Skill> getSkillById(UUID id) {
        Validator.requireId(id, "skill.id");
        return provider(Skill.class).getRecordById(id);
    }

    /**
     * Возвращает все навыки.
     *
     * @return список навыков
     */
    public List<Skill> getAllSkills() {
        return provider(Skill.class).getAllRecords().stream()
                .sorted(Comparator.comparing(s -> safe(s.getName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Обновляет навык.
     *
     * @param id идентификатор
     * @param name новое название
     * @param category новая категория
     * @return обновлённый навык
     */
    public Optional<Skill> updateSkill(UUID id, String name, String category) {
        Map<String, Object> ctx = context("id", id, "name", name);
        return tracked("updateSkill", Skill.class, ctx, () -> {
            Validator.requireId(id, "skill.id");
            Validator.requireNonBlank(name, "name");
            Validator.requireNonBlank(category, "category");
            Skill existing = requireExisting(Skill.class, id, "Навык");
            String normalizedName = clean(name);
            boolean duplicate = provider(Skill.class).getAllRecords().stream()
                    .anyMatch(skill -> !skill.getId().equals(id) && skill.getName() != null
                            && skill.getName().equalsIgnoreCase(normalizedName));
            if (duplicate) {
                throw new ValidationException("Навык с названием '" + normalizedName + "' уже существует");
            }
            existing.setName(normalizedName);
            existing.setCategory(clean(category));
            provider(Skill.class).updateRecord(existing);
            LOG.info("Обновлён навык: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет навык, если он не используется в карточках сотрудников и требованиях вакансий.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteSkill(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteSkill", Skill.class, ctx, () -> {
            Skill existing = requireExisting(Skill.class, id, "Навык");
            boolean usedByEmployee = provider(EmployeeSkill.class).getAllRecords().stream()
                    .anyMatch(link -> id.equals(link.getSkillId()));
            boolean usedByVacancy = provider(VacancySkill.class).getAllRecords().stream()
                    .anyMatch(link -> id.equals(link.getSkillId()));
            if (usedByEmployee || usedByVacancy) {
                throw new ValidationException("Нельзя удалить навык: он используется в связях сотрудников или вакансий");
            }
            if (!provider(Skill.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить навык с id=" + id);
            }
            LOG.info("Удалён навык: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Сотрудники (специалисты) ====================

    /**
     * Создаёт карточку IT-специалиста.
     *
     * @param fullName ФИО
     * @param email email
     * @param position должность
     * @param experienceYears общий опыт работы, лет
     * @param departmentId идентификатор подразделения
     * @return созданный сотрудник
     */
    public Optional<Employee> createEmployee(String fullName, String email, String position,
                                             int experienceYears, UUID departmentId) {
        Map<String, Object> ctx = context("fullName", fullName, "email", email, "position", position);
        return tracked("createEmployee", Employee.class, ctx, () -> {
            Validator.requireNonBlank(fullName, "fullName");
            Validator.requireEmail(email);
            Validator.requireNonBlank(position, "position");
            Validator.requireNonNegative(experienceYears, "experienceYears");
            Validator.requireId(departmentId, "departmentId");
            Department department = requireExisting(Department.class, departmentId, "Подразделение");
            Employee employee = new Employee(UUID.randomUUID(), clean(fullName), clean(email),
                    clean(position), experienceYears, department.getId());
            provider(Employee.class).saveRecord(employee);
            LOG.info("Создан сотрудник: {}", employee);
            return Optional.of(employee);
        });
    }

    /**
     * Возвращает сотрудника по идентификатору.
     *
     * @param id идентификатор
     * @return сотрудник или пустой Optional
     */
    public Optional<Employee> getEmployeeById(UUID id) {
        Validator.requireId(id, "employee.id");
        return provider(Employee.class).getRecordById(id);
    }

    /**
     * Возвращает всех сотрудников.
     *
     * @return список сотрудников
     */
    public List<Employee> getAllEmployees() {
        return provider(Employee.class).getAllRecords().stream()
                .sorted(Comparator.comparing(e -> safe(e.getFullName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Обновляет карточку сотрудника.
     *
     * @param id идентификатор
     * @param fullName ФИО
     * @param email email
     * @param position должность
     * @param experienceYears опыт работы, лет
     * @param departmentId идентификатор подразделения
     * @return обновлённый сотрудник
     */
    public Optional<Employee> updateEmployee(UUID id, String fullName, String email, String position,
                                             int experienceYears, UUID departmentId) {
        Map<String, Object> ctx = context("id", id, "fullName", fullName);
        return tracked("updateEmployee", Employee.class, ctx, () -> {
            Validator.requireId(id, "employee.id");
            Validator.requireNonBlank(fullName, "fullName");
            Validator.requireEmail(email);
            Validator.requireNonBlank(position, "position");
            Validator.requireNonNegative(experienceYears, "experienceYears");
            Validator.requireId(departmentId, "departmentId");
            requireExisting(Department.class, departmentId, "Подразделение");
            Employee existing = requireExisting(Employee.class, id, "Сотрудник");
            existing.setFullName(clean(fullName));
            existing.setEmail(clean(email));
            existing.setPosition(clean(position));
            existing.setExperienceYears(experienceYears);
            existing.setDepartmentId(departmentId);
            provider(Employee.class).updateRecord(existing);
            LOG.info("Обновлён сотрудник: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет сотрудника вместе с его навыками, откликами и назначениями,
     * не оставляя некорректных ссылок в других сущностях.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteEmployee(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteEmployee", Employee.class, ctx, () -> {
            Employee existing = requireExisting(Employee.class, id, "Сотрудник");
            provider(EmployeeSkill.class).getAllRecords().stream()
                    .filter(link -> id.equals(link.getEmployeeId()))
                    .map(EmployeeSkill::getId)
                    .collect(Collectors.toList())
                    .forEach(linkId -> provider(EmployeeSkill.class).deleteRecord(linkId));
            provider(Application.class).getAllRecords().stream()
                    .filter(app -> id.equals(app.getEmployeeId()))
                    .map(Application::getId)
                    .collect(Collectors.toList())
                    .forEach(appId -> provider(Application.class).deleteRecord(appId));
            provider(Assignment.class).getAllRecords().stream()
                    .filter(assignment -> id.equals(assignment.getEmployeeId()))
                    .map(Assignment::getId)
                    .collect(Collectors.toList())
                    .forEach(assignmentId -> provider(Assignment.class).deleteRecord(assignmentId));
            if (!provider(Employee.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить сотрудника с id=" + id);
            }
            LOG.info("Удалён сотрудник и связанные записи: {}", existing);
            return existing;
        });
        return true;
    }

    /**
     * Вариант использования «Просмотр специалистов».
     *
     * @return все специалисты, отсортированные по ФИО
     */
    public List<Employee> viewSpecialists() {
        LOG.debug("viewSpecialists: запрошен список специалистов");
        return getAllEmployees();
    }

    /**
     * Вариант использования «Просмотр информации о специалисте».
     *
     * @param employeeId идентификатор специалиста
     * @return карточка специалиста или пустой Optional
     */
    public Optional<EmployeeProfile> viewSpecialistProfile(UUID employeeId) {
        Validator.requireId(employeeId, "employee.id");
        LOG.debug("viewSpecialistProfile: employeeId={}", employeeId);
        Optional<Employee> employeeOptional = provider(Employee.class).getRecordById(employeeId);
        if (!employeeOptional.isPresent()) {
            return Optional.empty();
        }
        Employee employee = employeeOptional.get();
        String departmentName = employee.getDepartmentId() == null ? "" :
                provider(Department.class).getRecordById(employee.getDepartmentId())
                        .map(Department::getName).orElse("");
        Map<UUID, Skill> skillsById = provider(Skill.class).getAllRecords().stream()
                .collect(Collectors.toMap(Skill::getId, skill -> skill, (first, second) -> first));
        List<SkillLevelView> skills = provider(EmployeeSkill.class).getAllRecords().stream()
                .filter(link -> employeeId.equals(link.getEmployeeId()))
                .filter(link -> skillsById.containsKey(link.getSkillId()))
                .map(link -> {
                    Skill skill = skillsById.get(link.getSkillId());
                    return new SkillLevelView(link.getId(), skill.getId(), skill.getName(),
                            skill.getCategory(), link.getProficiencyLevel(), link.getExperienceMonths());
                })
                .sorted(Comparator.comparing(SkillLevelView::getSkillName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
        return Optional.of(new EmployeeProfile(employee, departmentName, skills));
    }

    /**
     * Вариант использования «Сортировка специалистов».
     *
     * @param field поле сортировки: fullName, position или experienceYears
     * @param ascending направление сортировки
     * @return отсортированный список специалистов
     */
    public List<Employee> sortSpecialists(String field, boolean ascending) {
        Validator.requireNonBlank(field, "sortField");
        String normalized = field.trim().toLowerCase(Locale.ROOT);
        Comparator<Employee> comparator;
        switch (normalized) {
            case "fullname":
                comparator = Comparator.comparing(e -> safe(e.getFullName()), String.CASE_INSENSITIVE_ORDER);
                break;
            case "position":
                comparator = Comparator.comparing(e -> safe(e.getPosition()), String.CASE_INSENSITIVE_ORDER);
                break;
            case "experienceyears":
                comparator = Comparator.comparingInt(Employee::getExperienceYears);
                break;
            default:
                throw new ValidationException("Неизвестное поле сортировки: " + field
                        + ". Допустимы: fullName, position, experienceYears");
        }
        if (!ascending) {
            comparator = comparator.reversed();
        }
        LOG.debug("sortSpecialists: field={}, ascending={}", field, ascending);
        return provider(Employee.class).getAllRecords().stream()
                .sorted(comparator.thenComparing(e -> safe(e.getFullName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Вариант использования «Фильтрация специалистов».
     *
     * @param position требуемая должность (nullable, регистронезависимо)
     * @param minExperience минимальный опыт работы (nullable)
     * @param departmentId идентификатор подразделения (nullable)
     * @return отфильтрованный список специалистов
     */
    public List<Employee> filterSpecialists(String position, Integer minExperience, UUID departmentId) {
        if (minExperience != null) {
            Validator.requireNonNegative(minExperience, "minExperience");
        }
        String positionFilter = position == null ? "" : position.trim();
        LOG.debug("filterSpecialists: position={}, minExperience={}, departmentId={}",
                position, minExperience, departmentId);
        return provider(Employee.class).getAllRecords().stream()
                .filter(employee -> positionFilter.isEmpty()
                        || (employee.getPosition() != null
                        && employee.getPosition().equalsIgnoreCase(positionFilter)))
                .filter(employee -> minExperience == null || employee.getExperienceYears() >= minExperience)
                .filter(employee -> departmentId == null || departmentId.equals(employee.getDepartmentId()))
                .sorted(Comparator.comparing(e -> safe(e.getFullName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Вариант использования «Поиск специалистов» с указанием навыков и опыта.
     *
     * @param namePart часть ФИО (nullable)
     * @param position должность (nullable)
     * @param minExperience минимальный опыт работы (nullable)
     * @param skillId идентификатор требуемого навыка (nullable)
     * @param minLevel минимальный уровень навыка (nullable; допускается только вместе с skillId)
     * @return подходящие специалисты
     */
    public List<Employee> searchSpecialists(String namePart, String position, Integer minExperience,
                                            UUID skillId, Integer minLevel) {
        if (minExperience != null) {
            Validator.requireNonNegative(minExperience, "minExperience");
        }
        int levelFilter = Constants.MIN_SKILL_LEVEL;
        if (minLevel != null) {
            if (skillId == null) {
                throw new ValidationException("Параметр minLevel может быть задан только вместе с skillId");
            }
            Validator.requireSkillLevel(minLevel, "minLevel");
            levelFilter = minLevel;
        }
        Set<UUID> employeeIdsBySkill = null;
        if (skillId != null) {
            final int requiredLevel = levelFilter;
            employeeIdsBySkill = provider(EmployeeSkill.class).getAllRecords().stream()
                    .filter(link -> skillId.equals(link.getSkillId())
                            && link.getProficiencyLevel() >= requiredLevel)
                    .map(EmployeeSkill::getEmployeeId)
                    .collect(Collectors.toSet());
        }
        String nameFilter = namePart == null ? "" : namePart.trim().toLowerCase(Locale.ROOT);
        String positionFilter = position == null ? "" : position.trim();
        final Set<UUID> skillEmployeeIds = employeeIdsBySkill;
        LOG.debug("searchSpecialists: namePart={}, position={}, minExperience={}, skillId={}, minLevel={}",
                namePart, position, minExperience, skillId, minLevel);
        return provider(Employee.class).getAllRecords().stream()
                .filter(employee -> nameFilter.isEmpty()
                        || safe(employee.getFullName()).toLowerCase(Locale.ROOT).contains(nameFilter))
                .filter(employee -> positionFilter.isEmpty()
                        || (employee.getPosition() != null
                        && employee.getPosition().equalsIgnoreCase(positionFilter)))
                .filter(employee -> minExperience == null || employee.getExperienceYears() >= minExperience)
                .filter(employee -> skillEmployeeIds == null || skillEmployeeIds.contains(employee.getId()))
                .sorted(Comparator.comparing(e -> safe(e.getFullName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Вариант использования «Поиск по требованиям вакансии»:
     * возвращает специалистов, полностью удовлетворяющих всем требованиям вакансии.
     *
     * @param vacancyId идентификатор вакансии
     * @return список подходящих специалистов
     */
    public List<Employee> searchByVacancyRequirements(UUID vacancyId) {
        Validator.requireId(vacancyId, "vacancy.id");
        Vacancy vacancy = requireExisting(Vacancy.class, vacancyId, "Вакансия");
        Map<UUID, Integer> requiredBySkill = provider(VacancySkill.class).getAllRecords().stream()
                .filter(requirement -> vacancy.getId().equals(requirement.getVacancyId()))
                .collect(Collectors.toMap(VacancySkill::getSkillId, VacancySkill::getRequiredLevel,
                        Math::max, LinkedHashMap::new));
        if (requiredBySkill.isEmpty()) {
            LOG.debug("searchByVacancyRequirements: у вакансии {} нет требований", vacancyId);
            return Collections.emptyList();
        }
        Map<UUID, Map<UUID, Integer>> levelsByEmployee = provider(EmployeeSkill.class).getAllRecords().stream()
                .collect(Collectors.groupingBy(EmployeeSkill::getEmployeeId,
                        Collectors.toMap(EmployeeSkill::getSkillId, EmployeeSkill::getProficiencyLevel,
                                Math::max)));
        LOG.debug("searchByVacancyRequirements: vacancyId={}, требований={}",
                vacancyId, requiredBySkill.size());
        return provider(Employee.class).getAllRecords().stream()
                .filter(employee -> {
                    Map<UUID, Integer> levels = levelsByEmployee.getOrDefault(employee.getId(),
                            Collections.emptyMap());
                    return requiredBySkill.entrySet().stream()
                            .allMatch(entry -> levels.getOrDefault(entry.getKey(), 0) >= entry.getValue());
                })
                .sorted(Comparator.comparing(e -> safe(e.getFullName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Вариант использования «Подбор кандидатов»: сравнивает навыки каждого специалиста
     * с требованиями вакансии и возвращает объяснимую оценку соответствия.
     *
     * @param vacancyId идентификатор вакансии
     * @return список кандидатов, отсортированный по убыванию оценки
     */
    public List<CandidateMatch> selectCandidates(UUID vacancyId) {
        Validator.requireId(vacancyId, "vacancy.id");
        Vacancy vacancy = requireExisting(Vacancy.class, vacancyId, "Вакансия");
        List<VacancySkill> requirements = provider(VacancySkill.class).getAllRecords().stream()
                .filter(requirement -> vacancy.getId().equals(requirement.getVacancyId()))
                .collect(Collectors.toList());
        if (requirements.isEmpty()) {
            LOG.info("selectCandidates: у вакансии {} не заданы требования — подбор невозможен", vacancyId);
            return Collections.emptyList();
        }
        Map<UUID, Skill> skillsById = provider(Skill.class).getAllRecords().stream()
                .collect(Collectors.toMap(Skill::getId, skill -> skill, (first, second) -> first));
        Map<UUID, Map<UUID, EmployeeSkill>> employeeSkills = provider(EmployeeSkill.class).getAllRecords().stream()
                .collect(Collectors.groupingBy(EmployeeSkill::getEmployeeId,
                        Collectors.toMap(EmployeeSkill::getSkillId, link -> link, (first, second) -> first)));
        List<CandidateMatch> matches = new ArrayList<>();
        for (Employee employee : provider(Employee.class).getAllRecords()) {
            Map<UUID, EmployeeSkill> links = employeeSkills.getOrDefault(employee.getId(),
                    Collections.emptyMap());
            double totalScore = 0.0;
            int matched = 0;
            List<String> details = new ArrayList<>();
            for (VacancySkill requirement : requirements) {
                Skill skill = skillsById.get(requirement.getSkillId());
                String skillName = skill == null ? "неизвестный навык" : skill.getName();
                EmployeeSkill link = links.get(requirement.getSkillId());
                int requiredLevel = requirement.getRequiredLevel();
                if (link == null) {
                    details.add("Навык " + skillName + ": отсутствует (требуется уровень "
                            + requiredLevel + ")");
                } else {
                    int actualLevel = link.getProficiencyLevel();
                    if (actualLevel >= requiredLevel) {
                        totalScore += 1.0;
                        matched++;
                        details.add("Навык " + skillName + ": уровень " + actualLevel
                                + " >= " + requiredLevel + " — выполнено");
                    } else {
                        double contribution = (double) actualLevel / (double) requiredLevel;
                        totalScore += contribution;
                        details.add(String.format(Locale.ROOT,
                                "Навык %s: уровень %d < %d — частично (%d/%d)",
                                skillName, actualLevel, requiredLevel, actualLevel, requiredLevel));
                    }
                }
            }
            double percent = Math.round((totalScore / requirements.size() * 100.0) * 100.0) / 100.0;
            if (percent > 0.0) {
                matches.add(new CandidateMatch(employee, percent, matched, requirements.size(), details));
            }
        }
        matches.sort(Comparator.comparingDouble(CandidateMatch::getScore).reversed()
                .thenComparing(match -> safe(match.getEmployee().getFullName()), String.CASE_INSENSITIVE_ORDER));
        LOG.info("selectCandidates: vacancyId={}, требований={}, найдено кандидатов={}",
                vacancyId, requirements.size(), matches.size());
        return matches;
    }

    // ==================== Навыки сотрудников ====================

    /**
     * Добавляет навык сотруднику.
     *
     * @param employeeId идентификатор сотрудника
     * @param skillId идентификатор навыка
     * @param proficiencyLevel уровень владения 1–5
     * @param experienceMonths опыт в месяцах
     * @return созданная связь
     */
    public Optional<EmployeeSkill> addEmployeeSkill(UUID employeeId, UUID skillId,
                                                    int proficiencyLevel, int experienceMonths) {
        Map<String, Object> ctx = context("employeeId", employeeId, "skillId", skillId,
                "proficiencyLevel", proficiencyLevel);
        return tracked("addEmployeeSkill", EmployeeSkill.class, ctx, () -> {
            Validator.requireId(employeeId, "employeeId");
            Validator.requireId(skillId, "skillId");
            Validator.requireSkillLevel(proficiencyLevel, "proficiencyLevel");
            Validator.requireNonNegative(experienceMonths, "experienceMonths");
            requireExisting(Employee.class, employeeId, "Сотрудник");
            requireExisting(Skill.class, skillId, "Навык");
            boolean duplicate = provider(EmployeeSkill.class).getAllRecords().stream()
                    .anyMatch(link -> employeeId.equals(link.getEmployeeId())
                            && skillId.equals(link.getSkillId()));
            if (duplicate) {
                throw new ValidationException("У сотрудника уже указан данный навык");
            }
            EmployeeSkill link = new EmployeeSkill(UUID.randomUUID(), employeeId, skillId,
                    proficiencyLevel, experienceMonths);
            provider(EmployeeSkill.class).saveRecord(link);
            LOG.info("Добавлен навык сотруднику: {}", link);
            return Optional.of(link);
        });
    }

    /**
     * Возвращает связь «сотрудник — навык» по идентификатору.
     *
     * @param id идентификатор связи
     * @return связь или пустой Optional
     */
    public Optional<EmployeeSkill> getEmployeeSkillById(UUID id) {
        Validator.requireId(id, "employeeSkill.id");
        return provider(EmployeeSkill.class).getRecordById(id);
    }

    /**
     * Возвращает навыки сотрудника.
     *
     * @param employeeId идентификатор сотрудника
     * @return список связей
     */
    public List<EmployeeSkill> getEmployeeSkillsByEmployee(UUID employeeId) {
        Validator.requireId(employeeId, "employeeId");
        requireExisting(Employee.class, employeeId, "Сотрудник");
        return provider(EmployeeSkill.class).getAllRecords().stream()
                .filter(link -> employeeId.equals(link.getEmployeeId()))
                .sorted(Comparator.comparing(link -> link.getSkillId().toString()))
                .collect(Collectors.toList());
    }

    /**
     * Возвращает все связи «сотрудник — навык».
     *
     * @return список связей
     */
    public List<EmployeeSkill> getAllEmployeeSkills() {
        return provider(EmployeeSkill.class).getAllRecords();
    }

    /**
     * Обновляет уровень и опыт владения навыком.
     *
     * @param id идентификатор связи
     * @param proficiencyLevel уровень 1–5
     * @param experienceMonths опыт в месяцах
     * @return обновлённая связь
     */
    public Optional<EmployeeSkill> updateEmployeeSkill(UUID id, int proficiencyLevel, int experienceMonths) {
        Map<String, Object> ctx = context("id", id, "proficiencyLevel", proficiencyLevel);
        return tracked("updateEmployeeSkill", EmployeeSkill.class, ctx, () -> {
            Validator.requireId(id, "employeeSkill.id");
            Validator.requireSkillLevel(proficiencyLevel, "proficiencyLevel");
            Validator.requireNonNegative(experienceMonths, "experienceMonths");
            EmployeeSkill existing = requireExisting(EmployeeSkill.class, id, "Навык сотрудника");
            existing.setProficiencyLevel(proficiencyLevel);
            existing.setExperienceMonths(experienceMonths);
            provider(EmployeeSkill.class).updateRecord(existing);
            LOG.info("Обновлён навык сотрудника: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет навык у сотрудника.
     *
     * @param id идентификатор связи
     * @return true при успешном удалении
     */
    public boolean deleteEmployeeSkill(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteEmployeeSkill", EmployeeSkill.class, ctx, () -> {
            EmployeeSkill existing = requireExisting(EmployeeSkill.class, id, "Навык сотрудника");
            if (!provider(EmployeeSkill.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить навык сотрудника с id=" + id);
            }
            LOG.info("Удалён навык сотрудника: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Вакансии ====================

    /**
     * Создаёт вакансию в статусе OPEN.
     *
     * @param title название вакансии
     * @param description описание
     * @param recruiterId идентификатор ответственного рекрутера
     * @return созданная вакансия
     */
    public Optional<Vacancy> createVacancy(String title, String description, UUID recruiterId) {
        Map<String, Object> ctx = context("title", title, "recruiterId", recruiterId);
        return tracked("createVacancy", Vacancy.class, ctx, () -> {
            Validator.requireNonBlank(title, "title");
            Validator.requireNonBlank(description, "description");
            Validator.requireId(recruiterId, "recruiterId");
            requireExisting(Recruiter.class, recruiterId, "Рекрутер");
            Vacancy vacancy = new Vacancy(UUID.randomUUID(), clean(title), clean(description),
                    VacancyStatus.OPEN, recruiterId, LocalDate.now());
            provider(Vacancy.class).saveRecord(vacancy);
            LOG.info("Создана вакансия: {}", vacancy);
            return Optional.of(vacancy);
        });
    }

    /**
     * Возвращает вакансию по идентификатору.
     *
     * @param id идентификатор
     * @return вакансия или пустой Optional
     */
    public Optional<Vacancy> getVacancyById(UUID id) {
        Validator.requireId(id, "vacancy.id");
        return provider(Vacancy.class).getRecordById(id);
    }

    /**
     * Возвращает все вакансии.
     *
     * @return список вакансий
     */
    public List<Vacancy> getAllVacancies() {
        return provider(Vacancy.class).getAllRecords().stream()
                .sorted(Comparator.comparing(v -> safe(v.getTitle()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Редактирует открытую вакансию.
     *
     * @param id идентификатор
     * @param title новое название
     * @param description новое описание
     * @return обновлённая вакансия
     */
    public Optional<Vacancy> updateVacancy(UUID id, String title, String description) {
        Map<String, Object> ctx = context("id", id, "title", title);
        return tracked("updateVacancy", Vacancy.class, ctx, () -> {
            Validator.requireId(id, "vacancy.id");
            Validator.requireNonBlank(title, "title");
            Validator.requireNonBlank(description, "description");
            Vacancy existing = requireExisting(Vacancy.class, id, "Вакансия");
            if (existing.getStatus() == VacancyStatus.CLOSED) {
                throw new ValidationException("Нельзя редактировать закрытую вакансию");
            }
            existing.setTitle(clean(title));
            existing.setDescription(clean(description));
            provider(Vacancy.class).updateRecord(existing);
            LOG.info("Обновлена вакансия: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Закрывает вакансию.
     *
     * @param id идентификатор
     * @return закрытая вакансия
     */
    public Optional<Vacancy> closeVacancy(UUID id) {
        Map<String, Object> ctx = context("id", id);
        return tracked("closeVacancy", Vacancy.class, ctx, () -> {
            Validator.requireId(id, "vacancy.id");
            Vacancy existing = requireExisting(Vacancy.class, id, "Вакансия");
            if (existing.getStatus() == VacancyStatus.CLOSED) {
                throw new ValidationException("Вакансия уже закрыта");
            }
            existing.setStatus(VacancyStatus.CLOSED);
            provider(Vacancy.class).updateRecord(existing);
            LOG.info("Закрыта вакансия: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет вакансию вместе с её требованиями и откликами.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteVacancy(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteVacancy", Vacancy.class, ctx, () -> {
            Vacancy existing = requireExisting(Vacancy.class, id, "Вакансия");
            provider(VacancySkill.class).getAllRecords().stream()
                    .filter(requirement -> id.equals(requirement.getVacancyId()))
                    .map(VacancySkill::getId)
                    .collect(Collectors.toList())
                    .forEach(requirementId -> provider(VacancySkill.class).deleteRecord(requirementId));
            provider(Application.class).getAllRecords().stream()
                    .filter(application -> id.equals(application.getVacancyId()))
                    .map(Application::getId)
                    .collect(Collectors.toList())
                    .forEach(applicationId -> provider(Application.class).deleteRecord(applicationId));
            if (!provider(Vacancy.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить вакансию с id=" + id);
            }
            LOG.info("Удалена вакансия и связанные записи: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Требования вакансий ====================

    /**
     * Добавляет требование к навыку для открытой вакансии.
     *
     * @param vacancyId идентификатор вакансии
     * @param skillId идентификатор навыка
     * @param requiredLevel требуемый уровень 1–5
     * @return созданное требование
     */
    public Optional<VacancySkill> addVacancyRequirement(UUID vacancyId, UUID skillId, int requiredLevel) {
        Map<String, Object> ctx = context("vacancyId", vacancyId, "skillId", skillId,
                "requiredLevel", requiredLevel);
        return tracked("addVacancyRequirement", VacancySkill.class, ctx, () -> {
            Validator.requireId(vacancyId, "vacancyId");
            Validator.requireId(skillId, "skillId");
            Validator.requireSkillLevel(requiredLevel, "requiredLevel");
            Vacancy vacancy = requireExisting(Vacancy.class, vacancyId, "Вакансия");
            if (vacancy.getStatus() == VacancyStatus.CLOSED) {
                throw new ValidationException("Нельзя изменять требования закрытой вакансии");
            }
            requireExisting(Skill.class, skillId, "Навык");
            boolean duplicate = provider(VacancySkill.class).getAllRecords().stream()
                    .anyMatch(requirement -> vacancyId.equals(requirement.getVacancyId())
                            && skillId.equals(requirement.getSkillId()));
            if (duplicate) {
                throw new ValidationException("Требование к данному навыку уже задано для вакансии");
            }
            VacancySkill requirement = new VacancySkill(UUID.randomUUID(), vacancyId, skillId, requiredLevel);
            provider(VacancySkill.class).saveRecord(requirement);
            LOG.info("Добавлено требование вакансии: {}", requirement);
            return Optional.of(requirement);
        });
    }

    /**
     * Возвращает требование вакансии по идентификатору.
     *
     * @param id идентификатор требования
     * @return требование или пустой Optional
     */
    public Optional<VacancySkill> getVacancyRequirementById(UUID id) {
        Validator.requireId(id, "vacancySkill.id");
        return provider(VacancySkill.class).getRecordById(id);
    }

    /**
     * Возвращает требования вакансии.
     *
     * @param vacancyId идентификатор вакансии
     * @return список требований
     */
    public List<VacancySkill> getVacancyRequirements(UUID vacancyId) {
        Validator.requireId(vacancyId, "vacancyId");
        requireExisting(Vacancy.class, vacancyId, "Вакансия");
        return provider(VacancySkill.class).getAllRecords().stream()
                .filter(requirement -> vacancyId.equals(requirement.getVacancyId()))
                .sorted(Comparator.comparing(requirement -> requirement.getSkillId().toString()))
                .collect(Collectors.toList());
    }

    /**
     * Возвращает все требования вакансий.
     *
     * @return список требований
     */
    public List<VacancySkill> getAllVacancyRequirements() {
        return provider(VacancySkill.class).getAllRecords();
    }

    /**
     * Обновляет требуемый уровень навыка.
     *
     * @param id идентификатор требования
     * @param requiredLevel требуемый уровень 1–5
     * @return обновлённое требование
     */
    public Optional<VacancySkill> updateVacancyRequirement(UUID id, int requiredLevel) {
        Map<String, Object> ctx = context("id", id, "requiredLevel", requiredLevel);
        return tracked("updateVacancyRequirement", VacancySkill.class, ctx, () -> {
            Validator.requireId(id, "vacancySkill.id");
            Validator.requireSkillLevel(requiredLevel, "requiredLevel");
            VacancySkill existing = requireExisting(VacancySkill.class, id, "Требование вакансии");
            Vacancy vacancy = requireExisting(Vacancy.class, existing.getVacancyId(), "Вакансия");
            if (vacancy.getStatus() == VacancyStatus.CLOSED) {
                throw new ValidationException("Нельзя изменять требования закрытой вакансии");
            }
            existing.setRequiredLevel(requiredLevel);
            provider(VacancySkill.class).updateRecord(existing);
            LOG.info("Обновлено требование вакансии: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет требование вакансии.
     *
     * @param id идентификатор требования
     * @return true при успешном удалении
     */
    public boolean deleteVacancyRequirement(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteVacancyRequirement", VacancySkill.class, ctx, () -> {
            VacancySkill existing = requireExisting(VacancySkill.class, id, "Требование вакансии");
            Vacancy vacancy = requireExisting(Vacancy.class, existing.getVacancyId(), "Вакансия");
            if (vacancy.getStatus() == VacancyStatus.CLOSED) {
                throw new ValidationException("Нельзя изменять требования закрытой вакансии");
            }
            if (!provider(VacancySkill.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить требование вакансии с id=" + id);
            }
            LOG.info("Удалено требование вакансии: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Отклики ====================

    /**
     * Создаёт отклик специалиста на открытую вакансию.
     *
     * @param vacancyId идентификатор вакансии
     * @param employeeId идентификатор сотрудника
     * @return созданный отклик
     */
    public Optional<Application> createApplication(UUID vacancyId, UUID employeeId) {
        Map<String, Object> ctx = context("vacancyId", vacancyId, "employeeId", employeeId);
        return tracked("createApplication", Application.class, ctx, () -> {
            Validator.requireId(vacancyId, "vacancyId");
            Validator.requireId(employeeId, "employeeId");
            Vacancy vacancy = requireExisting(Vacancy.class, vacancyId, "Вакансия");
            if (vacancy.getStatus() == VacancyStatus.CLOSED) {
                throw new ValidationException("Нельзя создать отклик на закрытую вакансию");
            }
            requireExisting(Employee.class, employeeId, "Сотрудник");
            boolean duplicate = provider(Application.class).getAllRecords().stream()
                    .anyMatch(application -> vacancyId.equals(application.getVacancyId())
                            && employeeId.equals(application.getEmployeeId()));
            if (duplicate) {
                throw new ValidationException("Отклик данного специалиста на вакансию уже существует");
            }
            Application application = new Application(UUID.randomUUID(), vacancyId, employeeId,
                    LocalDate.now(), ApplicationStatus.NEW);
            provider(Application.class).saveRecord(application);
            LOG.info("Создан отклик: {}", application);
            return Optional.of(application);
        });
    }

    /**
     * Возвращает отклик по идентификатору.
     *
     * @param id идентификатор
     * @return отклик или пустой Optional
     */
    public Optional<Application> getApplicationById(UUID id) {
        Validator.requireId(id, "application.id");
        return provider(Application.class).getRecordById(id);
    }

    /**
     * Возвращает все отклики.
     *
     * @return список откликов
     */
    public List<Application> getAllApplications() {
        return provider(Application.class).getAllRecords().stream()
                .sorted(Comparator.comparing(Application::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    /**
     * Вариант использования «Просмотр откликов».
     *
     * @return все отклики
     */
    public List<Application> viewApplications() {
        LOG.debug("viewApplications: запрошен список откликов");
        return getAllApplications();
    }

    /**
     * Вариант использования «Фильтрация откликов по статусу».
     *
     * @param status статус рассмотрения
     * @return отфильтрованный список откликов
     */
    public List<Application> viewApplicationsByStatus(ApplicationStatus status) {
        Validator.requireNotNull(status, "status");
        LOG.debug("viewApplicationsByStatus: status={}", status);
        return provider(Application.class).getAllRecords().stream()
                .filter(application -> status == application.getStatus())
                .sorted(Comparator.comparing(Application::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    /**
     * Вариант использования «Просмотр деталей отклика».
     *
     * @param applicationId идентификатор отклика
     * @return детальная информация или пустой Optional
     */
    public Optional<ApplicationDetails> viewApplicationDetails(UUID applicationId) {
        Validator.requireId(applicationId, "application.id");
        LOG.debug("viewApplicationDetails: applicationId={}", applicationId);
        Optional<Application> applicationOptional = provider(Application.class).getRecordById(applicationId);
        if (!applicationOptional.isPresent()) {
            return Optional.empty();
        }
        Application application = applicationOptional.get();
        String vacancyTitle = provider(Vacancy.class).getRecordById(application.getVacancyId())
                .map(Vacancy::getTitle).orElse("");
        Optional<Employee> employeeOptional = provider(Employee.class).getRecordById(application.getEmployeeId());
        String employeeName = employeeOptional.map(Employee::getFullName).orElse("");
        String employeeEmail = employeeOptional.map(Employee::getEmail).orElse("");
        return Optional.of(new ApplicationDetails(application, vacancyTitle, employeeName, employeeEmail));
    }

    /**
     * Возвращает отклики на вакансию.
     *
     * @param vacancyId идентификатор вакансии
     * @return список откликов
     */
    public List<Application> getApplicationsByVacancy(UUID vacancyId) {
        Validator.requireId(vacancyId, "vacancyId");
        requireExisting(Vacancy.class, vacancyId, "Вакансия");
        return provider(Application.class).getAllRecords().stream()
                .filter(application -> vacancyId.equals(application.getVacancyId()))
                .collect(Collectors.toList());
    }

    /**
     * Изменяет статус рассмотрения отклика с учётом допустимых переходов:
     * NEW → IN_REVIEW / REJECTED; IN_REVIEW → ACCEPTED / REJECTED.
     *
     * @param id идентификатор отклика
     * @param status новый статус
     * @return обновлённый отклик
     */
    public Optional<Application> updateApplicationStatus(UUID id, ApplicationStatus status) {
        Map<String, Object> ctx = context("id", id, "status", status);
        return tracked("updateApplicationStatus", Application.class, ctx, () -> {
            Validator.requireId(id, "application.id");
            Validator.requireNotNull(status, "status");
            Application existing = requireExisting(Application.class, id, "Отклик");
            ApplicationStatus current = existing.getStatus();
            if (current == status) {
                throw new ValidationException("Статус отклика уже равен " + status);
            }
            if (current == ApplicationStatus.ACCEPTED || current == ApplicationStatus.REJECTED) {
                throw new ValidationException("Нельзя изменить статус завершённого отклика: " + current);
            }
            if (current == ApplicationStatus.NEW
                    && status != ApplicationStatus.IN_REVIEW && status != ApplicationStatus.REJECTED) {
                throw new ValidationException("Из статуса NEW допустим переход только в IN_REVIEW или REJECTED");
            }
            if (current == ApplicationStatus.IN_REVIEW
                    && status != ApplicationStatus.ACCEPTED && status != ApplicationStatus.REJECTED) {
                throw new ValidationException("Из статуса IN_REVIEW допустим переход только в ACCEPTED или REJECTED");
            }
            existing.setStatus(status);
            provider(Application.class).updateRecord(existing);
            LOG.info("Обновлён статус отклика: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет отклик.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteApplication(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteApplication", Application.class, ctx, () -> {
            Application existing = requireExisting(Application.class, id, "Отклик");
            if (!provider(Application.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить отклик с id=" + id);
            }
            LOG.info("Удалён отклик: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Проекты ====================

    /**
     * Создаёт проект.
     *
     * @param name название проекта
     * @param description описание проекта
     * @param startDate дата начала
     * @param endDate дата окончания
     * @return созданный проект
     */
    public Optional<Project> createProject(String name, String description,
                                           LocalDate startDate, LocalDate endDate) {
        Map<String, Object> ctx = context("name", name, "startDate", startDate, "endDate", endDate);
        return tracked("createProject", Project.class, ctx, () -> {
            Validator.requireNonBlank(name, "name");
            Validator.requireNonBlank(description, "description");
            Validator.requireDateRange(startDate, endDate, "project");
            Project project = new Project(UUID.randomUUID(), clean(name), clean(description),
                    startDate, endDate);
            provider(Project.class).saveRecord(project);
            LOG.info("Создан проект: {}", project);
            return Optional.of(project);
        });
    }

    /**
     * Возвращает проект по идентификатору.
     *
     * @param id идентификатор
     * @return проект или пустой Optional
     */
    public Optional<Project> getProjectById(UUID id) {
        Validator.requireId(id, "project.id");
        return provider(Project.class).getRecordById(id);
    }

    /**
     * Возвращает все проекты.
     *
     * @return список проектов
     */
    public List<Project> getAllProjects() {
        return provider(Project.class).getAllRecords().stream()
                .sorted(Comparator.comparing(p -> safe(p.getName()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Обновляет проект, проверяя, что существующие назначения не выходят за новые сроки.
     *
     * @param id идентификатор
     * @param name новое название
     * @param description новое описание
     * @param startDate новая дата начала
     * @param endDate новая дата окончания
     * @return обновлённый проект
     */
    public Optional<Project> updateProject(UUID id, String name, String description,
                                           LocalDate startDate, LocalDate endDate) {
        Map<String, Object> ctx = context("id", id, "name", name);
        return tracked("updateProject", Project.class, ctx, () -> {
            Validator.requireId(id, "project.id");
            Validator.requireNonBlank(name, "name");
            Validator.requireNonBlank(description, "description");
            Validator.requireDateRange(startDate, endDate, "project");
            Project existing = requireExisting(Project.class, id, "Проект");
            boolean assignmentsOutside = provider(Assignment.class).getAllRecords().stream()
                    .filter(assignment -> id.equals(assignment.getProjectId()))
                    .anyMatch(assignment -> assignment.getStartDate().isBefore(startDate)
                            || assignment.getEndDate().isAfter(endDate));
            if (assignmentsOutside) {
                throw new ValidationException("Новые сроки проекта нарушают период существующих назначений");
            }
            existing.setName(clean(name));
            existing.setDescription(clean(description));
            existing.setStartDate(startDate);
            existing.setEndDate(endDate);
            provider(Project.class).updateRecord(existing);
            LOG.info("Обновлён проект: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет проект вместе с назначениями сотрудников.
     *
     * @param id идентификатор
     * @return true при успешном удалении
     */
    public boolean deleteProject(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteProject", Project.class, ctx, () -> {
            Project existing = requireExisting(Project.class, id, "Проект");
            provider(Assignment.class).getAllRecords().stream()
                    .filter(assignment -> id.equals(assignment.getProjectId()))
                    .map(Assignment::getId)
                    .collect(Collectors.toList())
                    .forEach(assignmentId -> provider(Assignment.class).deleteRecord(assignmentId));
            if (!provider(Project.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить проект с id=" + id);
            }
            LOG.info("Удалён проект и назначения: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Назначения на проекты ====================

    /**
     * Назначает сотрудника на проект с ролью и периодом участия.
     *
     * @param projectId идентификатор проекта
     * @param employeeId идентификатор сотрудника
     * @param role роль в команде
     * @param startDate дата начала участия
     * @param endDate дата окончания участия
     * @return созданное назначение
     */
    public Optional<Assignment> assignEmployeeToProject(UUID projectId, UUID employeeId, String role,
                                                        LocalDate startDate, LocalDate endDate) {
        Map<String, Object> ctx = context("projectId", projectId, "employeeId", employeeId, "role", role);
        return tracked("assignEmployeeToProject", Assignment.class, ctx, () -> {
            Validator.requireId(projectId, "projectId");
            Validator.requireId(employeeId, "employeeId");
            Validator.requireNonBlank(role, "role");
            Validator.requireDateRange(startDate, endDate, "assignment");
            Project project = requireExisting(Project.class, projectId, "Проект");
            requireExisting(Employee.class, employeeId, "Сотрудник");
            if (startDate.isBefore(project.getStartDate()) || endDate.isAfter(project.getEndDate())) {
                throw new ValidationException("Период участия выходит за сроки проекта ("
                        + project.getStartDate() + " — " + project.getEndDate() + ")");
            }
            boolean duplicate = provider(Assignment.class).getAllRecords().stream()
                    .anyMatch(assignment -> projectId.equals(assignment.getProjectId())
                            && employeeId.equals(assignment.getEmployeeId()));
            if (duplicate) {
                throw new ValidationException("Сотрудник уже назначен на данный проект");
            }
            Assignment assignment = new Assignment(UUID.randomUUID(), projectId, employeeId,
                    clean(role), startDate, endDate);
            provider(Assignment.class).saveRecord(assignment);
            LOG.info("Создано назначение на проект: {}", assignment);
            return Optional.of(assignment);
        });
    }

    /**
     * Возвращает назначение по идентификатору.
     *
     * @param id идентификатор
     * @return назначение или пустой Optional
     */
    public Optional<Assignment> getAssignmentById(UUID id) {
        Validator.requireId(id, "assignment.id");
        return provider(Assignment.class).getRecordById(id);
    }

    /**
     * Возвращает все назначения.
     *
     * @return список назначений
     */
    public List<Assignment> getAllAssignments() {
        return provider(Assignment.class).getAllRecords();
    }

    /**
     * Возвращает назначения сотрудников на проект (состав команды).
     *
     * @param projectId идентификатор проекта
     * @return список назначений
     */
    public List<Assignment> getAssignmentsByProject(UUID projectId) {
        Validator.requireId(projectId, "projectId");
        requireExisting(Project.class, projectId, "Проект");
        return provider(Assignment.class).getAllRecords().stream()
                .filter(assignment -> projectId.equals(assignment.getProjectId()))
                .sorted(Comparator.comparing(a -> safe(a.getRole()), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Возвращает назначения сотрудника.
     *
     * @param employeeId идентификатор сотрудника
     * @return список назначений
     */
    public List<Assignment> getAssignmentsByEmployee(UUID employeeId) {
        Validator.requireId(employeeId, "employeeId");
        requireExisting(Employee.class, employeeId, "Сотрудник");
        return provider(Assignment.class).getAllRecords().stream()
                .filter(assignment -> employeeId.equals(assignment.getEmployeeId()))
                .collect(Collectors.toList());
    }

    /**
     * Изменяет роль и период участия сотрудника в проекте.
     *
     * @param id идентификатор назначения
     * @param role новая роль
     * @param startDate новая дата начала
     * @param endDate новая дата окончания
     * @return обновлённое назначение
     */
    public Optional<Assignment> updateAssignment(UUID id, String role,
                                                 LocalDate startDate, LocalDate endDate) {
        Map<String, Object> ctx = context("id", id, "role", role);
        return tracked("updateAssignment", Assignment.class, ctx, () -> {
            Validator.requireId(id, "assignment.id");
            Validator.requireNonBlank(role, "role");
            Validator.requireDateRange(startDate, endDate, "assignment");
            Assignment existing = requireExisting(Assignment.class, id, "Назначение");
            Project project = requireExisting(Project.class, existing.getProjectId(), "Проект");
            if (startDate.isBefore(project.getStartDate()) || endDate.isAfter(project.getEndDate())) {
                throw new ValidationException("Период участия выходит за сроки проекта ("
                        + project.getStartDate() + " — " + project.getEndDate() + ")");
            }
            existing.setRole(clean(role));
            existing.setStartDate(startDate);
            existing.setEndDate(endDate);
            provider(Assignment.class).updateRecord(existing);
            LOG.info("Обновлено назначение: {}", existing);
            return Optional.of(existing);
        });
    }

    /**
     * Удаляет назначение сотрудника на проект.
     *
     * @param id идентификатор назначения
     * @return true при успешном удалении
     */
    public boolean deleteAssignment(UUID id) {
        Map<String, Object> ctx = context("id", id);
        tracked("deleteAssignment", Assignment.class, ctx, () -> {
            Assignment existing = requireExisting(Assignment.class, id, "Назначение");
            if (!provider(Assignment.class).deleteRecord(id)) {
                throw new DataAccessException("Не удалось удалить назначение с id=" + id);
            }
            LOG.info("Удалено назначение: {}", existing);
            return existing;
        });
        return true;
    }

    // ==================== Обработка ошибок и работа с файлами ====================

    /**
     * Загружает файл и возвращает количество прочитанных байт.
     * Демонстрирует конструкцию try-catch-finally и обёртывание ошибок
     * файловой системы в собственное исключение {@link DataAccessException}.
     *
     * @param fileName путь к файлу
     * @return количество прочитанных байт
     */
    public long uploadFile(String fileName) {
        Validator.requireNonBlank(fileName, "fileName");
        FileInputStream stream = null;
        long totalBytes = 0L;
        try {
            stream = new FileInputStream(fileName);
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                totalBytes += read;
            }
            LOG.info("uploadFile: файл '{}' успешно прочитан, байт={}", fileName, totalBytes);
            return totalBytes;
        } catch (IOException ex) {
            LOG.error("uploadFile: не удалось прочитать файл '{}'", fileName, ex);
            throw new DataAccessException("Не удалось загрузить файл '" + fileName + "': " + ex.getMessage(), ex);
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException closeEx) {
                    LOG.error("uploadFile: ошибка закрытия файла '{}'", fileName, closeEx);
                }
            }
            LOG.debug("uploadFile: блок finally выполнен для '{}'", fileName);
        }
    }

    /**
     * Читает текстовый файл и проверяет контекст: количество строк и наличие
     * обязательной подстроки. Демонстрирует положительный и отрицательный сценарии
     * обработки ошибок файловых операций.
     *
     * @param fileName путь к файлу
     * @param expectedLines ожидаемое количество строк (отрицательное значение — не проверять)
     * @param requiredSubstring обязательная подстрока (null или пустая строка — не проверять)
     * @return прочитанные строки файла
     */
    public List<String> loadTextFile(String fileName, int expectedLines, String requiredSubstring) {
        Validator.requireNonBlank(fileName, "fileName");
        if (expectedLines < -1) {
            throw new ValidationException("Параметр expectedLines не может быть меньше -1");
        }
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(fileName),
                    StandardCharsets.UTF_8));
            List<String> lines = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            if (expectedLines >= 0 && lines.size() != expectedLines) {
                throw new ValidationException("Количество строк в файле '" + fileName + "' не совпадает: ожидалось "
                        + expectedLines + ", получено " + lines.size());
            }
            if (requiredSubstring != null && !requiredSubstring.isEmpty()
                    && lines.stream().noneMatch(item -> item.contains(requiredSubstring))) {
                throw new ValidationException("Файл '" + fileName + "' не содержит обязательную строку '"
                        + requiredSubstring + "'");
            }
            LOG.info("loadTextFile: файл '{}' проверен успешно, строк={}", fileName, lines.size());
            return lines;
        } catch (IOException ex) {
            LOG.error("loadTextFile: ошибка чтения файла '{}'", fileName, ex);
            throw new DataAccessException("Не удалось прочитать файл '" + fileName + "': " + ex.getMessage(), ex);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException closeEx) {
                    LOG.error("loadTextFile: ошибка закрытия файла '{}'", fileName, closeEx);
                }
            }
            LOG.debug("loadTextFile: блок finally выполнен для '{}'", fileName);
        }
    }

    // ==================== История изменений ====================

    /**
     * Возвращает все записи истории изменений.
     *
     * @return список записей
     */
    public List<HistoryContent> getAllHistory() {
        return historyService.getAllHistory();
    }

    /**
     * Возвращает записи истории по имени класса сущности.
     *
     * @param className простое имя класса
     * @return список записей
     */
    public List<HistoryContent> getHistoryByClassName(String className) {
        Validator.requireNonBlank(className, "className");
        return historyService.getHistoryByClassName(className);
    }

    /**
     * Возвращает записи истории по идентификатору объекта.
     *
     * @param objectId идентификатор объекта
     * @return список записей
     */
    public List<HistoryContent> getHistoryForObject(UUID objectId) {
        Validator.requireId(objectId, "objectId");
        return historyService.getHistoryForObject(objectId);
    }

    /**
     * Возвращает записи истории по статусу.
     *
     * @param status статус
     * @return список записей
     */
    public List<HistoryContent> getHistoryByStatus(HistoryStatus status) {
        Validator.requireNotNull(status, "status");
        return historyService.getHistoryByStatus(status);
    }

    /**
     * Находит запись истории по идентификатору.
     *
     * @param id идентификатор записи
     * @return запись истории
     */
    public Optional<HistoryContent> getHistoryById(UUID id) {
        Validator.requireId(id, "history.id");
        return historyService.getHistoryById(id);
    }
}
