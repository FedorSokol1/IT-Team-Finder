package ru.sfedu.itteamfinder.api.cli;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.ItTeamFinderClient;
import ru.sfedu.itteamfinder.Constants;
import ru.sfedu.itteamfinder.api.dto.CandidateMatch;
import ru.sfedu.itteamfinder.api.dto.EmployeeProfile;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.config.ConfigUtils;
import ru.sfedu.itteamfinder.data.StorageType;
import ru.sfedu.itteamfinder.exception.ConfigurationException;
import ru.sfedu.itteamfinder.exception.ItTeamFinderException;
import ru.sfedu.itteamfinder.history.InMemoryHistoryRepository;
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

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Обработчик командной строки приложения IT Team Finder.
 * Реализует консольный сценарий работы с библиотекой: CRUD-команды,
 * поиск и подбор специалистов, формирование команды, историю изменений,
 * демонстрационные команды конфигурации и файловых операций.
 */
public final class CliRunner {

    private static final Logger LOG = LogManager.getLogger(CliRunner.class);

    private CliRunner() {
    }

    /**
     * Выполняет команду CLI.
     *
     * @param args аргументы командной строки (первый аргумент — команда)
     * @param config конфигурация приложения
     * @return код возврата (0 — успех, 1 — ошибка)
     */
    public static int run(String[] args, AppConfig config) {
        if (args == null || args.length == 0) {
            printHelp();
            return 0;
        }
        String command = args[0].trim().toLowerCase();
        Map<String, String> options = parseOptions(args, 1);
        try {
            switch (command) {
                case "help":
                case "-h":
                case "--help":
                    printHelp();
                    return 0;
                case "system-info":
                    try (ItTeamFinderClient client = new ItTeamFinderClient(config)) {
                        client.logBasicSystemInfo();
                    }
                    return 0;
                case "demo":
                    return runDemo(config);
                case "list-specialists":
                    return withClient(config, client -> {
                        List<Employee> employees = client.viewSpecialists();
                        LOG.info("Специалисты ({}):", employees.size());
                        for (Employee employee : employees) {
                            LOG.info("  {}", employee);
                        }
                    });
                case "list-departments":
                    return withClient(config, client -> {
                        for (Department department : client.getAllDepartments()) {
                            LOG.info("  {}", department);
                        }
                    });
                case "list-vacancies":
                    return withClient(config, client -> {
                        for (Vacancy vacancy : client.getAllVacancies()) {
                            LOG.info("  {}", vacancy);
                        }
                    });
                case "list-applications":
                    return withClient(config, client -> {
                        for (Application application : client.getAllApplications()) {
                            LOG.info("  {}", application);
                        }
                    });
                case "create-department":
                    return withClient(config, client -> {
                        Department department = client.createDepartment(
                                required(options, "name"), optional(options, "description", ""))
                                .orElseThrow();
                        LOG.info("Создано подразделение: {}", department);
                    });
                case "create-skill":
                    return withClient(config, client -> {
                        Skill skill = client.createSkill(required(options, "name"),
                                optional(options, "category", "общие")).orElseThrow();
                        LOG.info("Создан навык: {}", skill);
                    });
                case "create-employee":
                    return withClient(config, client -> {
                        Employee employee = client.createEmployee(
                                required(options, "full-name"),
                                required(options, "email"),
                                required(options, "position"),
                                intOption(options, "experience-years", 0),
                                uuidRequired(options, "department-id")).orElseThrow();
                        LOG.info("Создан сотрудник: {}", employee);
                    });
                case "create-vacancy":
                    return withClient(config, client -> {
                        Vacancy vacancy = client.createVacancy(
                                required(options, "title"),
                                optional(options, "description", "Описание вакансии"),
                                uuidRequired(options, "recruiter-id")).orElseThrow();
                        LOG.info("Создана вакансия: {}", vacancy);
                    });
                case "view-specialist":
                    return withClient(config, client -> {
                        Optional<EmployeeProfile> profile = client.viewSpecialistProfile(
                                uuidRequired(options, "employee-id"));
                        LOG.info("Карточка специалиста: {}", profile.orElse(null));
                    });
                case "sort-specialists":
                    return withClient(config, client -> {
                        List<Employee> sorted = client.sortSpecialists(
                                optional(options, "field", "fullName"),
                                !"false".equalsIgnoreCase(optional(options, "ascending", "true")));
                        LOG.info("Отсортированные специалисты ({}):", sorted.size());
                        for (Employee employee : sorted) {
                            LOG.info("  {}", employee);
                        }
                    });
                case "filter-specialists":
                    return withClient(config, client -> {
                        List<Employee> filtered = client.filterSpecialists(
                                optional(options, "position", null),
                                options.containsKey("min-experience")
                                        ? Integer.valueOf(options.get("min-experience")) : null,
                                options.containsKey("department-id")
                                        ? UUID.fromString(options.get("department-id")) : null);
                        LOG.info("Отфильтрованные специалисты ({}):", filtered.size());
                        for (Employee employee : filtered) {
                            LOG.info("  {}", employee);
                        }
                    });
                case "search-specialists":
                    return withClient(config, client -> {
                        List<Employee> found = client.searchSpecialists(
                                optional(options, "name-part", null),
                                optional(options, "position", null),
                                options.containsKey("min-experience")
                                        ? Integer.valueOf(options.get("min-experience")) : null,
                                options.containsKey("skill-id") ? UUID.fromString(options.get("skill-id")) : null,
                                options.containsKey("min-level")
                                        ? Integer.valueOf(options.get("min-level")) : null);
                        LOG.info("Результаты поиска специалистов ({}):", found.size());
                        for (Employee employee : found) {
                            LOG.info("  {}", employee);
                        }
                    });
                case "select-candidates":
                    return withClient(config, client -> {
                        List<CandidateMatch> candidates = client.selectCandidates(
                                uuidRequired(options, "vacancy-id"));
                        LOG.info("Подобранные кандидаты ({}):", candidates.size());
                        for (CandidateMatch match : candidates) {
                            LOG.info("  {} — {}% ({} из {} требований): {}", match.getEmployee().getFullName(),
                                    match.getScore(), match.getMatchedRequirements(),
                                    match.getTotalRequirements(), match.getDetails());
                        }
                    });
                case "search-by-vacancy":
                    return withClient(config, client -> {
                        List<Employee> found = client.searchByVacancyRequirements(
                                uuidRequired(options, "vacancy-id"));
                        LOG.info("Специалисты, полностью соответствующие требованиям ({}):", found.size());
                        for (Employee employee : found) {
                            LOG.info("  {}", employee);
                        }
                    });
                case "form-team":
                    return withClient(config, client -> formTeam(client, options));
                case "history":
                    return withClient(config, client -> {
                        List<HistoryContent> history;
                        if (options.containsKey("class")) {
                            history = client.getHistoryByClassName(options.get("class"));
                        } else if (options.containsKey("status")) {
                            history = client.getHistoryByStatus(HistoryStatus.valueOf(
                                    options.get("status").toUpperCase()));
                        } else {
                            history = client.getAllHistory();
                        }
                        LOG.info("Записи истории ({}):", history.size());
                        for (HistoryContent content : history) {
                            LOG.info("  [{}] {} {} — {} (actor={})", content.getCreatedDate(),
                                    content.getStatus(), content.getClassName(),
                                    content.getMethodName(), content.getActor());
                        }
                    });
                case "config-list":
                    return configList(config, options);
                case "config-map":
                    return configMap(config, options);
                case "upload-file":
                    return withClient(config, client -> {
                        long bytes = client.uploadFile(required(options, "file"));
                        LOG.info("Файл прочитан, количество байт: {}", bytes);
                    });
                case "load-text-file":
                    return withClient(config, client -> {
                        List<String> lines = client.loadTextFile(
                                required(options, "file"),
                                intOption(options, "expected-lines", -1),
                                optional(options, "substring", null));
                        LOG.info("Файл прочитан, строк: {}", lines.size());
                        for (String line : lines) {
                            LOG.info("  {}", line);
                        }
                    });
                default:
                    LOG.error("Неизвестная команда: {}. Используйте 'help' для просмотра списка команд.", command);
                    return 1;
            }
        } catch (ItTeamFinderException ex) {
            LOG.error("Ошибка выполнения команды '{}': {}", command, ex.getMessage(), ex);
            return 1;
        } catch (RuntimeException ex) {
            LOG.error("Непредвиденная ошибка выполнения команды '{}': {}", command, ex.getMessage(), ex);
            return 1;
        }
    }

    private static int withClient(AppConfig config, ClientAction action) {
        try (ItTeamFinderClient client = new ItTeamFinderClient(config)) {
            action.accept(client);
            return 0;
        }
    }

    @FunctionalInterface
    private interface ClientAction {
        void accept(ItTeamFinderClient client);
    }

    private static int runDemo(AppConfig config) {
        // Демонстрационный сценарий выполняется в памяти, чтобы его можно было
        // повторять без очистки файловых хранилищ и без работающего сервера MongoDB.
        try (ItTeamFinderClient client = new ItTeamFinderClient(config, StorageType.MEMORY,
                new InMemoryHistoryRepository())) {
            client.logBasicSystemInfo();
            LOG.debug("CliRunner: запуск демонстрационного сценария (хранилище MEMORY, история в памяти)");
            LOG.info("===== Демонстрационный сценарий IT Team Finder =====");

            Department backend = client.createDepartment("Backend-разработка", "Подразделение серверной разработки")
                    .orElseThrow();
            Department analytics = client.createDepartment("Аналитика", "Подразделение анализа данных")
                    .orElseThrow();
            LOG.info("Подразделения: {}; {}", backend.getName(), analytics.getName());

            Recruiter recruiter = client.createRecruiter("Иванова Мария Сергеевна", "recruiter@itteamfinder.ru",
                    "IT-рекрутинг").orElseThrow();
            LOG.info("Рекрутер: {}", recruiter.getFullName());

            Skill java = client.createSkill("Java", "Языки программирования").orElseThrow();
            Skill sql = client.createSkill("SQL", "Базы данных").orElseThrow();
            Skill spring = client.createSkill("Spring Boot", "Фреймворки").orElseThrow();
            Skill ml = client.createSkill("Машинное обучение", "Data Science").orElseThrow();

            Employee petrov = client.createEmployee("Петров Алексей Иванович", "petrov@itteamfinder.ru",
                    "Backend-разработчик", 5, backend.getId()).orElseThrow();
            Employee smirnova = client.createEmployee("Смирнова Ольга Павловна", "smirnova@itteamfinder.ru",
                    "Backend-разработчик", 3, backend.getId()).orElseThrow();
            Employee kuznetsov = client.createEmployee("Кузнецов Дмитрий Олегович",
                    "kuznetsov@itteamfinder.ru", "Аналитик данных", 2, analytics.getId()).orElseThrow();
            Employee novikova = client.createEmployee("Новикова Анна Викторовна", "novikova@itteamfinder.ru",
                    "Backend-разработчик", 1, backend.getId()).orElseThrow();

            client.addEmployeeSkill(petrov.getId(), java.getId(), 5, 60).orElseThrow();
            client.addEmployeeSkill(petrov.getId(), sql.getId(), 4, 48).orElseThrow();
            client.addEmployeeSkill(petrov.getId(), spring.getId(), 4, 36).orElseThrow();
            client.addEmployeeSkill(smirnova.getId(), java.getId(), 3, 30).orElseThrow();
            client.addEmployeeSkill(smirnova.getId(), sql.getId(), 4, 36).orElseThrow();
            client.addEmployeeSkill(kuznetsov.getId(), sql.getId(), 4, 24).orElseThrow();
            client.addEmployeeSkill(kuznetsov.getId(), ml.getId(), 3, 18).orElseThrow();
            client.addEmployeeSkill(novikova.getId(), java.getId(), 2, 12).orElseThrow();

            Vacancy vacancy = client.createVacancy("Backend-разработчик (Java)",
                    "Разработка микросервисов на Java и Spring Boot, проектирование схем БД.",
                    recruiter.getId()).orElseThrow();
            client.addVacancyRequirement(vacancy.getId(), java.getId(), 4).orElseThrow();
            client.addVacancyRequirement(vacancy.getId(), sql.getId(), 3).orElseThrow();
            client.addVacancyRequirement(vacancy.getId(), spring.getId(), 3).orElseThrow();

            LOG.info("--- Поиск специалистов по навыку Java (уровень >= 3), опыт >= 2 ---");
            List<Employee> searched = client.searchSpecialists(null, null, 2, java.getId(), 3);
            searched.forEach(employee -> LOG.info("  {}", employee));

            LOG.info("--- Сортировка специалистов по опыту (по убыванию) ---");
            client.sortSpecialists("experienceYears", false)
                    .forEach(employee -> LOG.info("  {} — {} лет", employee.getFullName(),
                            employee.getExperienceYears()));

            LOG.info("--- Подбор кандидатов на вакансию '{}' ---", vacancy.getTitle());
            List<CandidateMatch> matches = client.selectCandidates(vacancy.getId());
            for (CandidateMatch match : matches) {
                LOG.info("  {} — {}% ({} из {}): {}", match.getEmployee().getFullName(),
                        match.getScore(), match.getMatchedRequirements(),
                        match.getTotalRequirements(), match.getDetails());
            }

            Application application = client.createApplication(vacancy.getId(), petrov.getId()).orElseThrow();
            client.updateApplicationStatus(application.getId(), ApplicationStatus.IN_REVIEW).orElseThrow();
            client.updateApplicationStatus(application.getId(), ApplicationStatus.ACCEPTED).orElseThrow();
            client.viewApplicationDetails(application.getId())
                    .ifPresent(details -> LOG.info("Детали отклика: {}", details));

            LocalDate today = LocalDate.now();
            Project project = client.createProject("Портал подбора IT-команд",
                    "Создание веб-портала для подбора специалистов в проектные команды.",
                    today, today.plusMonths(3)).orElseThrow();
            Assignment lead = client.assignEmployeeToProject(project.getId(), petrov.getId(),
                    "Техлид", today, today.plusMonths(3)).orElseThrow();
            Assignment analyst = client.assignEmployeeToProject(project.getId(), kuznetsov.getId(),
                    "Аналитик данных", today, today.plusMonths(2)).orElseThrow();
            LOG.info("Команда проекта '{}': {}", project.getName(),
                    client.getAssignmentsByProject(project.getId()));

            LOG.info("--- История изменений (последние 5 записей) ---");
            List<HistoryContent> history = client.getAllHistory();
            int from = Math.max(0, history.size() - 5);
            for (int i = history.size() - 1; i >= from; i--) {
                HistoryContent content = history.get(i);
                LOG.info("  [{}] {} {}.{}", content.getCreatedDate(), content.getStatus(),
                        content.getClassName(), content.getMethodName());
            }
            LOG.info("Всего записей истории: {}", history.size());
            LOG.info("Назначения: {}; {}", lead.getRole(), analyst.getRole());
            LOG.info("===== Демонстрационный сценарий завершён =====");
            return 0;
        }
    }

    private static void formTeam(ItTeamFinderClient client, Map<String, String> options) {
        UUID projectId = uuidRequired(options, "project-id");
        UUID employeeId = uuidRequired(options, "employee-id");
        String role = required(options, "role");
        LocalDate start = options.containsKey("start-date")
                ? LocalDate.parse(options.get("start-date")) : LocalDate.now();
        LocalDate end = options.containsKey("end-date")
                ? LocalDate.parse(options.get("end-date")) : start.plusMonths(1);
        Assignment assignment = client.assignEmployeeToProject(projectId, employeeId, role, start, end)
                .orElseThrow();
        LOG.info("Сотрудник назначен на проект: {}", assignment);
    }

    private static int configList(AppConfig config, Map<String, String> options) {
        String key = required(options, "key");
        AppConfig source = config;
        if (options.containsKey("file")) {
            source = ConfigUtils.load(Paths.get(options.get("file")));
        }
        List<String> list = source.getList(key);
        LOG.info("List<String> для ключа '{}': {}", key, list);
        return 0;
    }

    private static int configMap(AppConfig config, Map<String, String> options) {
        String key = required(options, "key");
        AppConfig source = config;
        if (options.containsKey("file")) {
            source = ConfigUtils.load(Paths.get(options.get("file")));
        }
        Map<Integer, String> map = source.getIntKeyMap(key);
        LOG.info("Map<Integer, String> для ключа '{}': {}", key, map);
        return 0;
    }

    private static void printHelp() {
        LOG.info("IT Team Finder — консольный интерфейс библиотеки подбора IT-специалистов");
        LOG.info("Использование: java -jar itteamfinder.jar <команда> [--параметр=значение ...]");
        LOG.info("Команды:");
        LOG.info("  help                                        — справка");
        LOG.info("  system-info                                 — информация о системе и тест журналирования");
        LOG.info("  demo                                        — полный демонстрационный сценарий");
        LOG.info("  list-specialists | list-departments | list-vacancies | list-applications");
        LOG.info("  create-department --name=... [--description=...]");
        LOG.info("  create-skill --name=... [--category=...]");
        LOG.info("  create-employee --full-name=... --email=... --position=... "
                + "--experience-years=... --department-id=...");
        LOG.info("  create-vacancy --title=... --description=... --recruiter-id=...");
        LOG.info("  view-specialist --employee-id=...");
        LOG.info("  sort-specialists --field=fullName|position|experienceYears --ascending=true|false");
        LOG.info("  filter-specialists [--position=...] [--min-experience=...] [--department-id=...]");
        LOG.info("  search-specialists [--name-part=...] [--position=...] [--min-experience=...] "
                + "[--skill-id=...] [--min-level=...]");
        LOG.info("  select-candidates --vacancy-id=...");
        LOG.info("  search-by-vacancy --vacancy-id=...");
        LOG.info("  form-team --project-id=... --employee-id=... --role=... "
                + "[--start-date=YYYY-MM-DD] [--end-date=YYYY-MM-DD]");
        LOG.info("  history [--class=...] [--status=SUCCESS|FAULT]");
        LOG.info("  config-list --key=... [--file=...]");
        LOG.info("  config-map --key=... [--file=...]");
        LOG.info("  upload-file --file=...");
        LOG.info("  load-text-file --file=... [--expected-lines=...] [--substring=...]");
        LOG.info("Путь к конфигурации задаётся системным свойством -Dconfig.path=<файл> "
                + "или файлом environment.properties в рабочем каталоге.");
    }

    private static Map<String, String> parseOptions(String[] args, int start) {
        Map<String, String> options = new LinkedHashMap<>();
        int i = start;
        while (i < args.length) {
            String token = args[i];
            if (token == null) {
                i++;
                continue;
            }
            if (token.startsWith("--")) {
                String body = token.substring(2);
                int eq = body.indexOf('=');
                if (eq >= 0) {
                    options.put(body.substring(0, eq).trim(), body.substring(eq + 1).trim());
                } else if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    options.put(body.trim(), args[i + 1].trim());
                    i++;
                } else {
                    options.put(body.trim(), "true");
                }
            }
            i++;
        }
        return options;
    }

    private static String required(Map<String, String> options, String key) {
        String value = options.get(key);
        if (value == null || value.trim().isEmpty()) {
            throw new ConfigurationException("Не указан обязательный параметр команды: --" + key);
        }
        return value.trim();
    }

    private static String optional(Map<String, String> options, String key, String defaultValue) {
        String value = options.get(key);
        return value == null ? defaultValue : value.trim();
    }

    private static int intOption(Map<String, String> options, String key, int defaultValue) {
        String value = options.get(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new ConfigurationException("Параметр --" + key + " должен быть целым числом: " + value, ex);
        }
    }

    private static UUID uuidRequired(Map<String, String> options, String key) {
        String value = required(options, key);
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ConfigurationException("Параметр --" + key + " должен быть UUID: " + value, ex);
        }
    }
}
