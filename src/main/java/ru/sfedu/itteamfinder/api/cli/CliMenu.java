package ru.sfedu.itteamfinder.api.cli;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.itteamfinder.ItTeamFinderClient;
import ru.sfedu.itteamfinder.api.dto.ApplicationDetails;
import ru.sfedu.itteamfinder.api.dto.CandidateMatch;
import ru.sfedu.itteamfinder.api.dto.EmployeeProfile;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.config.ConfigUtils;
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
import ru.sfedu.itteamfinder.model.VacancyStatus;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Полноценное интерактивное консольное меню IT Team Finder.
 * Покрывает все варианты использования диаграммы прецедентов:
 * просмотр, сортировку, фильтрацию и поиск специалистов, подбор кандидатов,
 * ведение вакансий, требований, откликов, проектов и проектных команд,
 * а также справочники, историю изменений, конфигурацию и файловые операции.
 */
public final class CliMenu {

    private static final Logger LOG = LogManager.getLogger(CliMenu.class);

    private final AppConfig config;
    private final ItTeamFinderClient client;
    private final BufferedReader in;
    private final PrintWriter out;
    private boolean running = true;
    private boolean eof;

    /**
     * Создаёт меню для переданного клиента и потоков ввода-вывода.
     *
     * @param config конфигурация приложения
     * @param client открытый клиент библиотеки
     * @param in поток ввода пользователя
     * @param out поток вывода меню
     */
    public CliMenu(AppConfig config, ItTeamFinderClient client, BufferedReader in, PrintWriter out) {
        this.config = config;
        this.client = client;
        this.in = in;
        this.out = out;
    }

    /**
     * Запускает интерактивное меню в стандартных потоках ввода-вывода.
     *
     * @param config конфигурация приложения
     * @return код возврата (0 — успех, 1 — критическая ошибка запуска)
     */
    public static int run(AppConfig config) {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintWriter writer = new PrintWriter(System.out, true);
        return run(config, reader, writer);
    }

    /**
     * Запускает интерактивное меню с заданными потоками (удобно для тестов).
     *
     * @param config конфигурация приложения
     * @param in поток ввода пользователя
     * @param out поток вывода меню
     * @return код возврата (0 — успех, 1 — критическая ошибка запуска)
     */
    public static int run(AppConfig config, BufferedReader in, PrintWriter out) {
        try (ItTeamFinderClient client = new ItTeamFinderClient(config)) {
            CliMenu menu = new CliMenu(config, client, in, out);
            menu.loop();
            return 0;
        } catch (RuntimeException ex) {
            out.println("Критическая ошибка запуска меню: " + ex.getMessage());
            LOG.error("CliMenu: критическая ошибка — {}", ex.getMessage(), ex);
            return 1;
        }
    }

    private void loop() {
        LOG.debug("CliMenu: запуск интерактивного меню, storage={}", client.getStorageType());
        out.println("============================================================");
        out.println(" IT Team Finder — интерактивное консольное меню");
        out.println(" Хранилище: " + client.getStorageType());
        out.println(" Подсказка: пустой ввод в поле обычно отменяет действие.");
        out.println("============================================================");
        while (running && !eof) {
            printMainMenu();
            String choice = prompt("Выберите раздел: ");
            if (eof || choice == null) {
                break;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        specialistsMenu();
                        break;
                    case "2":
                        vacanciesMenu();
                        break;
                    case "3":
                        matchingMenu();
                        break;
                    case "4":
                        applicationsMenu();
                        break;
                    case "5":
                        projectsMenu();
                        break;
                    case "6":
                        directoriesMenu();
                        break;
                    case "7":
                        historyMenu();
                        break;
                    case "8":
                        serviceMenu();
                        break;
                    case "0":
                    case "q":
                    case "exit":
                    case "выход":
                        running = false;
                        break;
                    default:
                        if (!handleCommandReference(choice)) out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
        out.println("Работа приложения завершена.");
        LOG.debug("CliMenu: завершение работы меню");
    }

    private void printMainMenu() {
        out.println("\n---------------- ГЛАВНОЕ МЕНЮ ----------------");
        out.println("1. Специалисты (просмотр, поиск, CRUD, навыки)");
        out.println("2. Вакансии и требования");
        out.println("3. Подбор кандидатов");
        out.println("4. Отклики");
        out.println("5. Проекты и проектные команды");
        out.println("6. Справочники (подразделения, рекрутеры, навыки)");
        out.println("7. История изменений");
        out.println("8. Сервис: демо, конфигурация, файлы, система");
        out.println("9. Все команды CLI (справка)");
        out.println("0. Выход");
    }

    // ==================== 1. Специалисты ====================

    private void specialistsMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- СПЕЦИАЛИСТЫ ----------------");
            out.println("1. Просмотреть всех специалистов");
            out.println("2. Просмотреть карточку специалиста");
            out.println("3. Отсортировать специалистов");
            out.println("4. Отфильтровать специалистов");
            out.println("5. Найти специалистов");
            out.println("6. Создать специалиста");
            out.println("7. Изменить специалиста");
            out.println("8. Удалить специалиста");
            out.println("9. Навыки специалиста (список, добавить, изменить, удалить)");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Специалисты", client.viewSpecialists());
                        break;
                    case "2":
                        actionViewSpecialistProfile();
                        break;
                    case "3":
                        actionSortSpecialists();
                        break;
                    case "4":
                        actionFilterSpecialists();
                        break;
                    case "5":
                        actionSearchSpecialists();
                        break;
                    case "6":
                        actionCreateEmployee();
                        break;
                    case "7":
                        actionUpdateEmployee();
                        break;
                    case "8":
                        actionDeleteEmployee();
                        break;
                    case "9":
                        employeeSkillsMenu();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionViewSpecialistProfile() {
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        Optional<EmployeeProfile> profile = client.viewSpecialistProfile(employeeId);
        if (profile.isPresent()) {
            EmployeeProfile value = profile.get();
            out.println("Карточка специалиста:");
            out.println("  Сотрудник: " + value.getEmployee());
            out.println("  Подразделение: " + value.getDepartmentName());
            out.println("  Навыки (" + value.getSkills().size() + "):");
            for (ru.sfedu.itteamfinder.api.dto.SkillLevelView skill : value.getSkills()) {
                out.println("    - " + skill.getSkillName() + " [" + skill.getCategory()
                        + "], уровень " + skill.getProficiencyLevel()
                        + ", опыт " + skill.getExperienceMonths() + " мес., id связи "
                        + skill.getEmployeeSkillId());
            }
        } else {
            out.println("Специалист не найден.");
        }
    }

    private void actionSortSpecialists() {
        out.println("Допустимые поля: fullName, position, experienceYears.");
        String field = askTextDefault("Поле сортировки", "fullName");
        if (field == null) {
            return;
        }
        Boolean ascending = askBoolean("По возрастанию? (y/n)", true);
        if (ascending == null) {
            return;
        }
        printList("Отсортированные специалисты", client.sortSpecialists(field, ascending));
    }

    private void actionFilterSpecialists() {
        String position = askOptionalText("Должность (Enter — не фильтровать)");
        if (eof) {
            return;
        }
        Integer minExperience = askOptionalInt("Минимальный опыт работы (Enter — не фильтровать)");
        if (eof) {
            return;
        }
        UUID departmentId = null;
        String filterByDepartment = askText("Фильтровать по подразделению? (y/n): ");
        if (filterByDepartment == null) {
            return;
        }
        if (isYes(filterByDepartment)) {
            departmentId = pickDepartment("Выберите подразделение");
            if (departmentId == null) {
                return;
            }
        }
        printList("Отфильтрованные специалисты",
                client.filterSpecialists(position, minExperience, departmentId));
    }

    private void actionSearchSpecialists() {
        String namePart = askOptionalText("Часть ФИО (Enter — не учитывать)");
        if (eof) {
            return;
        }
        String position = askOptionalText("Должность (Enter — не учитывать)");
        if (eof) {
            return;
        }
        Integer minExperience = askOptionalInt("Минимальный опыт работы (Enter — не учитывать)");
        if (eof) {
            return;
        }
        UUID skillId = null;
        Integer minLevel = null;
        String filterBySkill = askText("Учитывать навык? (y/n): ");
        if (filterBySkill == null) {
            return;
        }
        if (isYes(filterBySkill)) {
            skillId = pickSkill("Выберите навык");
            if (skillId == null) {
                return;
            }
            minLevel = askInt("Минимальный уровень навыка 1–5 (Enter — 1): ", null);
            if (eof) {
                return;
            }
            if (minLevel == null) {
                minLevel = 1;
            }
        }
        printList("Результаты поиска специалистов",
                client.searchSpecialists(namePart, position, minExperience, skillId, minLevel));
    }

    private void actionCreateEmployee() {
        UUID departmentId = pickDepartment("Выберите подразделение для специалиста");
        if (departmentId == null) {
            out.println("Сначала создайте подразделение в разделе «Справочники».");
            return;
        }
        String fullName = askText("ФИО специалиста");
        if (fullName == null) {
            return;
        }
        String email = askText("Email");
        if (email == null) {
            return;
        }
        String position = askText("Должность");
        if (position == null) {
            return;
        }
        Integer experience = askInt("Опыт работы, лет", null);
        if (experience == null) {
            return;
        }
        Employee created = client.createEmployee(fullName, email, position, experience, departmentId)
                .get();
        out.println("Создан специалист: " + created);
    }

    private void actionUpdateEmployee() {
        UUID employeeId = pickEmployee("Выберите специалиста для изменения");
        if (employeeId == null) {
            return;
        }
        Employee current = client.getEmployeeById(employeeId).get();
        String fullName = askTextDefault("Новое ФИО", current.getFullName());
        if (fullName == null) {
            return;
        }
        String email = askTextDefault("Новый email", current.getEmail());
        if (email == null) {
            return;
        }
        String position = askTextDefault("Новая должность", current.getPosition());
        if (position == null) {
            return;
        }
        Integer experience = askIntDefault("Новый опыт работы, лет", current.getExperienceYears());
        if (experience == null) {
            return;
        }
        out.println("Текущее подразделение: " + departmentLabel(current.getDepartmentId()));
        UUID departmentId = pickDepartment("Выберите новое подразделение (Enter — оставить текущее)");
        if (eof) {
            return;
        }
        if (departmentId == null) {
            departmentId = current.getDepartmentId();
        }
        Employee updated = client.updateEmployee(employeeId, fullName, email, position, experience, departmentId)
                .get();
        out.println("Обновлён специалист: " + updated);
    }

    private void actionDeleteEmployee() {
        UUID employeeId = pickEmployee("Выберите специалиста для удаления");
        if (employeeId == null) {
            return;
        }
        if (!confirm("Удалить специалиста и связанные с ним навыки, отклики и назначения?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteEmployee(employeeId);
        out.println("Специалист удалён: " + employeeId);
    }

    private void employeeSkillsMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- НАВЫКИ СПЕЦИАЛИСТА ----------------");
            out.println("1. Показать навыки специалиста");
            out.println("2. Добавить навык специалисту");
            out.println("3. Изменить уровень и опыт навыка");
            out.println("4. Удалить навык у специалиста");
            out.println("0. Назад");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        actionListEmployeeSkills();
                        break;
                    case "2":
                        actionAddEmployeeSkill();
                        break;
                    case "3":
                        actionUpdateEmployeeSkill();
                        break;
                    case "4":
                        actionDeleteEmployeeSkill();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionListEmployeeSkills() {
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        printEmployeeSkills(employeeId);
    }

    private void actionAddEmployeeSkill() {
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        UUID skillId = pickSkill("Выберите навык");
        if (skillId == null) {
            return;
        }
        Integer level = askInt("Уровень владения 1–5", null);
        if (level == null) {
            return;
        }
        Integer months = askInt("Опыт владения навыком, месяцев", null);
        if (months == null) {
            return;
        }
        EmployeeSkill created = client.addEmployeeSkill(employeeId, skillId, level, months).get();
        out.println("Добавлен навык специалисту: " + created);
    }

    private void actionUpdateEmployeeSkill() {
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        List<EmployeeSkill> links = client.getEmployeeSkillsByEmployee(employeeId);
        UUID linkId = pickEmployeeSkill("Выберите навык специалиста", links);
        if (linkId == null) {
            return;
        }
        EmployeeSkill current = links.stream()
                .filter(link -> linkId.equals(link.getId())).findFirst().get();
        Integer level = askIntDefault("Новый уровень владения 1–5", current.getProficiencyLevel());
        if (level == null) {
            return;
        }
        Integer months = askIntDefault("Новый опыт владения, месяцев", current.getExperienceMonths());
        if (months == null) {
            return;
        }
        EmployeeSkill updated = client.updateEmployeeSkill(linkId, level, months).get();
        out.println("Обновлён навык специалиста: " + updated);
    }

    private void actionDeleteEmployeeSkill() {
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        List<EmployeeSkill> links = client.getEmployeeSkillsByEmployee(employeeId);
        UUID linkId = pickEmployeeSkill("Выберите навык для удаления", links);
        if (linkId == null) {
            return;
        }
        if (!confirm("Удалить навык у специалиста?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteEmployeeSkill(linkId);
        out.println("Навык специалиста удалён: " + linkId);
    }

    // ==================== 2. Вакансии ====================

    private void vacanciesMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- ВАКАНСИИ И ТРЕБОВАНИЯ ----------------");
            out.println("1. Просмотреть все вакансии");
            out.println("2. Показать вакансию по идентификатору");
            out.println("3. Создать вакансию");
            out.println("4. Редактировать открытую вакансию");
            out.println("5. Закрыть вакансию");
            out.println("6. Удалить вакансию");
            out.println("7. Показать требования вакансии");
            out.println("8. Добавить требование к вакансии");
            out.println("9. Изменить требуемый уровень навыка");
            out.println("10. Удалить требование вакансии");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Вакансии", client.getAllVacancies());
                        break;
                    case "2":
                        actionViewVacancyById();
                        break;
                    case "3":
                        actionCreateVacancy();
                        break;
                    case "4":
                        actionUpdateVacancy();
                        break;
                    case "5":
                        actionCloseVacancy();
                        break;
                    case "6":
                        actionDeleteVacancy();
                        break;
                    case "7":
                        actionListVacancyRequirements();
                        break;
                    case "8":
                        actionAddVacancyRequirement();
                        break;
                    case "9":
                        actionUpdateVacancyRequirement();
                        break;
                    case "10":
                        actionDeleteVacancyRequirement();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionViewVacancyById() {
        UUID vacancyId = pickVacancy("Выберите вакансию");
        if (vacancyId == null) {
            return;
        }
        out.println(client.getVacancyById(vacancyId)
                .map(v -> "Вакансия: " + v).orElse("Вакансия не найдена."));
    }

    private void actionCreateVacancy() {
        UUID recruiterId = pickRecruiter("Выберите ответственного рекрутера");
        if (recruiterId == null) {
            out.println("Сначала создайте рекрутера в разделе «Справочники».");
            return;
        }
        String title = askText("Название вакансии");
        if (title == null) {
            return;
        }
        String description = askText("Описание вакансии");
        if (description == null) {
            return;
        }
        Vacancy created = client.createVacancy(title, description, recruiterId).get();
        out.println("Создана вакансия: " + created);
        out.println("Требования к вакансии добавляются в пункте 8 меню «Вакансии и требования».");
    }

    private void actionUpdateVacancy() {
        UUID vacancyId = pickVacancy("Выберите вакансию для редактирования");
        if (vacancyId == null) {
            return;
        }
        Vacancy current = client.getVacancyById(vacancyId).get();
        String title = askTextDefault("Новое название", current.getTitle());
        if (title == null) {
            return;
        }
        String description = askTextDefault("Новое описание", current.getDescription());
        if (description == null) {
            return;
        }
        Vacancy updated = client.updateVacancy(vacancyId, title, description).get();
        out.println("Обновлена вакансия: " + updated);
    }

    private void actionCloseVacancy() {
        UUID vacancyId = pickVacancy("Выберите открытую вакансию для закрытия");
        if (vacancyId == null) {
            return;
        }
        if (!confirm("Закрыть вакансию? После закрытия редактирование и новые отклики запрещены.")) {
            out.println("Закрытие отменено.");
            return;
        }
        Vacancy closed = client.closeVacancy(vacancyId).get();
        out.println("Вакансия закрыта: " + closed);
    }

    private void actionDeleteVacancy() {
        UUID vacancyId = pickVacancy("Выберите вакансию для удаления");
        if (vacancyId == null) {
            return;
        }
        if (!confirm("Удалить вакансию вместе с требованиями и откликами?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteVacancy(vacancyId);
        out.println("Вакансия удалена: " + vacancyId);
    }

    private void actionListVacancyRequirements() {
        UUID vacancyId = pickVacancy("Выберите вакансию");
        if (vacancyId == null) {
            return;
        }
        printVacancyRequirements(vacancyId);
    }

    private void actionAddVacancyRequirement() {
        UUID vacancyId = pickVacancy("Выберите открытую вакансию");
        if (vacancyId == null) {
            return;
        }
        UUID skillId = pickSkill("Выберите требуемый навык");
        if (skillId == null) {
            return;
        }
        Integer level = askInt("Требуемый уровень навыка 1–5", null);
        if (level == null) {
            return;
        }
        VacancySkill created = client.addVacancyRequirement(vacancyId, skillId, level).get();
        out.println("Добавлено требование вакансии: " + created);
    }

    private void actionUpdateVacancyRequirement() {
        UUID vacancyId = pickVacancy("Выберите вакансию");
        if (vacancyId == null) {
            return;
        }
        List<VacancySkill> requirements = client.getVacancyRequirements(vacancyId);
        UUID requirementId = pickVacancyRequirement("Выберите требование", requirements);
        if (requirementId == null) {
            return;
        }
        VacancySkill current = requirements.stream()
                .filter(req -> requirementId.equals(req.getId())).findFirst().get();
        Integer level = askIntDefault("Новый требуемый уровень 1–5", current.getRequiredLevel());
        if (level == null) {
            return;
        }
        VacancySkill updated = client.updateVacancyRequirement(requirementId, level).get();
        out.println("Обновлено требование вакансии: " + updated);
    }

    private void actionDeleteVacancyRequirement() {
        UUID vacancyId = pickVacancy("Выберите вакансию");
        if (vacancyId == null) {
            return;
        }
        List<VacancySkill> requirements = client.getVacancyRequirements(vacancyId);
        UUID requirementId = pickVacancyRequirement("Выберите требование для удаления", requirements);
        if (requirementId == null) {
            return;
        }
        if (!confirm("Удалить требование вакансии?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteVacancyRequirement(requirementId);
        out.println("Требование вакансии удалено: " + requirementId);
    }

    // ==================== 3. Подбор кандидатов ====================

    private void matchingMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- ПОДБОР КАНДИДАТОВ ----------------");
            out.println("1. Подобрать кандидатов с оценкой соответствия");
            out.println("2. Найти специалистов, полностью подходящих под требования");
            out.println("3. Показать требования вакансии");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        actionSelectCandidates();
                        break;
                    case "2":
                        actionSearchByVacancyRequirements();
                        break;
                    case "3":
                        actionListVacancyRequirements();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionSelectCandidates() {
        UUID vacancyId = pickVacancy("Выберите вакансию для подбора");
        if (vacancyId == null) {
            return;
        }
        List<CandidateMatch> matches = client.selectCandidates(vacancyId);
        out.println("--- Подобранные кандидаты (" + matches.size() + ") ---");
        if (matches.isEmpty()) {
            out.println("  Кандидаты не найдены (проверьте, что у вакансии заданы требования).");
            return;
        }
        for (CandidateMatch match : matches) {
            out.println("  " + match.getEmployee().getFullName() + " — " + match.getScore()
                    + "% (" + match.getMatchedRequirements() + " из " + match.getTotalRequirements()
                    + " требований), id=" + match.getEmployee().getId());
            for (String detail : match.getDetails()) {
                out.println("      - " + detail);
            }
        }
    }

    private void actionSearchByVacancyRequirements() {
        UUID vacancyId = pickVacancy("Выберите вакансию");
        if (vacancyId == null) {
            return;
        }
        printList("Специалисты, полностью соответствующие требованиям",
                client.searchByVacancyRequirements(vacancyId));
    }

    // ==================== 4. Отклики ====================

    private void applicationsMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- ОТКЛИКИ ----------------");
            out.println("1. Просмотреть все отклики");
            out.println("2. Отклики по статусу");
            out.println("3. Просмотреть детали отклика");
            out.println("4. Отклики на вакансию");
            out.println("5. Создать отклик");
            out.println("6. Изменить статус отклика");
            out.println("7. Удалить отклик");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Отклики", client.viewApplications());
                        break;
                    case "2":
                        actionApplicationsByStatus();
                        break;
                    case "3":
                        actionViewApplicationDetails();
                        break;
                    case "4":
                        actionApplicationsByVacancy();
                        break;
                    case "5":
                        actionCreateApplication();
                        break;
                    case "6":
                        actionUpdateApplicationStatus();
                        break;
                    case "7":
                        actionDeleteApplication();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionApplicationsByStatus() {
        ApplicationStatus status = askApplicationStatus();
        if (status == null) {
            return;
        }
        printList("Отклики со статусом " + status, client.viewApplicationsByStatus(status));
    }

    private void actionViewApplicationDetails() {
        UUID applicationId = pickApplication("Выберите отклик");
        if (applicationId == null) {
            return;
        }
        Optional<ApplicationDetails> details = client.viewApplicationDetails(applicationId);
        if (details.isPresent()) {
            ApplicationDetails value = details.get();
            out.println("Детали отклика:");
            out.println("  Отклик: " + value.getApplication());
            out.println("  Вакансия: " + value.getVacancyTitle());
            out.println("  Специалист: " + value.getEmployeeFullName() + " <" + value.getEmployeeEmail() + ">");
        } else {
            out.println("Отклик не найден.");
        }
    }

    private void actionApplicationsByVacancy() {
        UUID vacancyId = pickVacancy("Выберите вакансию");
        if (vacancyId == null) {
            return;
        }
        printList("Отклики на вакансию", client.getApplicationsByVacancy(vacancyId));
    }

    private void actionCreateApplication() {
        UUID vacancyId = pickVacancy("Выберите открытую вакансию");
        if (vacancyId == null) {
            return;
        }
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        Application created = client.createApplication(vacancyId, employeeId).get();
        out.println("Создан отклик: " + created);
    }

    private void actionUpdateApplicationStatus() {
        UUID applicationId = pickApplication("Выберите отклик");
        if (applicationId == null) {
            return;
        }
        Application current = client.getApplicationById(applicationId).get();
        out.println("Текущий статус: " + current.getStatus());
        out.println("Допустимые переходы: NEW -> IN_REVIEW/REJECTED; IN_REVIEW -> ACCEPTED/REJECTED.");
        ApplicationStatus status = askApplicationStatus();
        if (status == null) {
            return;
        }
        Application updated = client.updateApplicationStatus(applicationId, status).get();
        out.println("Статус отклика изменён: " + updated);
    }

    private void actionDeleteApplication() {
        UUID applicationId = pickApplication("Выберите отклик для удаления");
        if (applicationId == null) {
            return;
        }
        if (!confirm("Удалить отклик?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteApplication(applicationId);
        out.println("Отклик удалён: " + applicationId);
    }

    // ==================== 5. Проекты и команды ====================

    private void projectsMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- ПРОЕКТЫ И КОМАНДЫ ----------------");
            out.println("1. Просмотреть все проекты");
            out.println("2. Создать проект");
            out.println("3. Изменить проект");
            out.println("4. Удалить проект");
            out.println("5. Сформировать команду: назначить сотрудника на проект");
            out.println("6. Показать состав команды проекта");
            out.println("7. Просмотреть все назначения");
            out.println("8. Назначения сотрудника");
            out.println("9. Изменить назначение (роль и период)");
            out.println("10. Удалить назначение");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Проекты", client.getAllProjects());
                        break;
                    case "2":
                        actionCreateProject();
                        break;
                    case "3":
                        actionUpdateProject();
                        break;
                    case "4":
                        actionDeleteProject();
                        break;
                    case "5":
                        actionAssignEmployee();
                        break;
                    case "6":
                        actionProjectTeam();
                        break;
                    case "7":
                        printList("Все назначения", client.getAllAssignments());
                        break;
                    case "8":
                        actionEmployeeAssignments();
                        break;
                    case "9":
                        actionUpdateAssignment();
                        break;
                    case "10":
                        actionDeleteAssignment();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionCreateProject() {
        String name = askText("Название проекта");
        if (name == null) {
            return;
        }
        String description = askText("Описание проекта");
        if (description == null) {
            return;
        }
        LocalDate start = askDate("Дата начала (YYYY-MM-DD)", LocalDate.now());
        if (start == null) {
            return;
        }
        LocalDate end = askDate("Дата окончания (YYYY-MM-DD)", start.plusMonths(3));
        if (end == null) {
            return;
        }
        Project created = client.createProject(name, description, start, end).get();
        out.println("Создан проект: " + created);
    }

    private void actionUpdateProject() {
        UUID projectId = pickProject("Выберите проект для изменения");
        if (projectId == null) {
            return;
        }
        Project current = client.getProjectById(projectId).get();
        String name = askTextDefault("Новое название", current.getName());
        if (name == null) {
            return;
        }
        String description = askTextDefault("Новое описание", current.getDescription());
        if (description == null) {
            return;
        }
        LocalDate start = askDate("Новая дата начала (YYYY-MM-DD)", current.getStartDate());
        if (start == null) {
            return;
        }
        LocalDate end = askDate("Новая дата окончания (YYYY-MM-DD)", current.getEndDate());
        if (end == null) {
            return;
        }
        Project updated = client.updateProject(projectId, name, description, start, end).get();
        out.println("Обновлён проект: " + updated);
    }

    private void actionDeleteProject() {
        UUID projectId = pickProject("Выберите проект для удаления");
        if (projectId == null) {
            return;
        }
        if (!confirm("Удалить проект вместе с назначениями сотрудников?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteProject(projectId);
        out.println("Проект удалён: " + projectId);
    }

    private void actionAssignEmployee() {
        UUID projectId = pickProject("Выберите проект");
        if (projectId == null) {
            return;
        }
        UUID employeeId = pickEmployee("Выберите специалиста для назначения");
        if (employeeId == null) {
            return;
        }
        Project project = client.getProjectById(projectId).get();
        String role = askText("Роль в команде");
        if (role == null) {
            return;
        }
        LocalDate start = askDate("Дата начала участия (YYYY-MM-DD)", project.getStartDate());
        if (start == null) {
            return;
        }
        LocalDate end = askDate("Дата окончания участия (YYYY-MM-DD)", project.getEndDate());
        if (end == null) {
            return;
        }
        Assignment assignment = client.assignEmployeeToProject(projectId, employeeId, role, start, end)
                .get();
        out.println("Сотрудник назначен на проект: " + assignment);
    }

    private void actionProjectTeam() {
        UUID projectId = pickProject("Выберите проект");
        if (projectId == null) {
            return;
        }
        List<Assignment> assignments = client.getAssignmentsByProject(projectId);
        out.println("--- Команда проекта (" + assignments.size() + ") ---");
        for (Assignment assignment : assignments) {
            out.println("  " + employeeLabel(assignment.getEmployeeId()) + " — роль: "
                    + assignment.getRole() + ", период: " + assignment.getStartDate() + " — "
                    + assignment.getEndDate() + ", id=" + assignment.getId());
        }
    }

    private void actionEmployeeAssignments() {
        UUID employeeId = pickEmployee("Выберите специалиста");
        if (employeeId == null) {
            return;
        }
        printList("Назначения сотрудника", client.getAssignmentsByEmployee(employeeId));
    }

    private void actionUpdateAssignment() {
        List<Assignment> assignments = client.getAllAssignments();
        UUID assignmentId = pickAssignment("Выберите назначение для изменения", assignments);
        if (assignmentId == null) {
            return;
        }
        Assignment current = assignments.stream()
                .filter(a -> assignmentId.equals(a.getId())).findFirst().get();
        String role = askTextDefault("Новая роль", current.getRole());
        if (role == null) {
            return;
        }
        LocalDate start = askDate("Новая дата начала (YYYY-MM-DD)", current.getStartDate());
        if (start == null) {
            return;
        }
        LocalDate end = askDate("Новая дата окончания (YYYY-MM-DD)", current.getEndDate());
        if (end == null) {
            return;
        }
        Assignment updated = client.updateAssignment(assignmentId, role, start, end).get();
        out.println("Обновлено назначение: " + updated);
    }

    private void actionDeleteAssignment() {
        List<Assignment> assignments = client.getAllAssignments();
        UUID assignmentId = pickAssignment("Выберите назначение для удаления", assignments);
        if (assignmentId == null) {
            return;
        }
        if (!confirm("Удалить назначение сотрудника на проект?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteAssignment(assignmentId);
        out.println("Назначение удалено: " + assignmentId);
    }

    // ==================== 6. Справочники ====================

    private void directoriesMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- СПРАВОЧНИКИ ----------------");
            out.println("1. Подразделения");
            out.println("2. Рекрутеры");
            out.println("3. Навыки");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите справочник: ");
            if (eof || choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1":
                    departmentsMenu();
                    break;
                case "2":
                    recruitersMenu();
                    break;
                case "3":
                    skillsMenu();
                    break;
                case "0":
                    return;
                default:
                    out.println("Неизвестный пункт меню: " + choice);
                    break;
            }
        }
    }

    private void departmentsMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- ПОДРАЗДЕЛЕНИЯ ----------------");
            out.println("1. Список подразделений");
            out.println("2. Создать подразделение");
            out.println("3. Изменить подразделение");
            out.println("4. Удалить подразделение");
            out.println("0. Назад");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Подразделения", client.getAllDepartments());
                        break;
                    case "2":
                        actionCreateDepartment();
                        break;
                    case "3":
                        actionUpdateDepartment();
                        break;
                    case "4":
                        actionDeleteDepartment();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionCreateDepartment() {
        String name = askText("Название подразделения");
        if (name == null) {
            return;
        }
        String description = askText("Описание подразделения");
        if (description == null) {
            return;
        }
        Department created = client.createDepartment(name, description).get();
        out.println("Создано подразделение: " + created);
    }

    private void actionUpdateDepartment() {
        UUID departmentId = pickDepartment("Выберите подразделение для изменения");
        if (departmentId == null) {
            return;
        }
        Department current = client.getDepartmentById(departmentId).get();
        String name = askTextDefault("Новое название", current.getName());
        if (name == null) {
            return;
        }
        String description = askTextDefault("Новое описание", current.getDescription());
        if (description == null) {
            return;
        }
        Department updated = client.updateDepartment(departmentId, name, description).get();
        out.println("Обновлено подразделение: " + updated);
    }

    private void actionDeleteDepartment() {
        UUID departmentId = pickDepartment("Выберите подразделение для удаления");
        if (departmentId == null) {
            return;
        }
        if (!confirm("Удалить подразделение?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteDepartment(departmentId);
        out.println("Подразделение удалено: " + departmentId);
    }

    private void recruitersMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- РЕКРУТЕРЫ ----------------");
            out.println("1. Список рекрутеров");
            out.println("2. Создать рекрутера");
            out.println("3. Изменить рекрутера");
            out.println("4. Удалить рекрутера");
            out.println("0. Назад");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Рекрутеры", client.getAllRecruiters());
                        break;
                    case "2":
                        actionCreateRecruiter();
                        break;
                    case "3":
                        actionUpdateRecruiter();
                        break;
                    case "4":
                        actionDeleteRecruiter();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionCreateRecruiter() {
        String fullName = askText("ФИО рекрутера");
        if (fullName == null) {
            return;
        }
        String email = askText("Email рекрутера");
        if (email == null) {
            return;
        }
        String specialization = askText("Специализация рекрутера");
        if (specialization == null) {
            return;
        }
        Recruiter created = client.createRecruiter(fullName, email, specialization).get();
        out.println("Создан рекрутер: " + created);
    }

    private void actionUpdateRecruiter() {
        UUID recruiterId = pickRecruiter("Выберите рекрутера для изменения");
        if (recruiterId == null) {
            return;
        }
        Recruiter current = client.getRecruiterById(recruiterId).get();
        String fullName = askTextDefault("Новое ФИО", current.getFullName());
        if (fullName == null) {
            return;
        }
        String email = askTextDefault("Новый email", current.getEmail());
        if (email == null) {
            return;
        }
        String specialization = askTextDefault("Новая специализация", current.getSpecialization());
        if (specialization == null) {
            return;
        }
        Recruiter updated = client.updateRecruiter(recruiterId, fullName, email, specialization).get();
        out.println("Обновлён рекрутер: " + updated);
    }

    private void actionDeleteRecruiter() {
        UUID recruiterId = pickRecruiter("Выберите рекрутера для удаления");
        if (recruiterId == null) {
            return;
        }
        if (!confirm("Удалить рекрутера?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteRecruiter(recruiterId);
        out.println("Рекрутер удалён: " + recruiterId);
    }

    private void skillsMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- НАВЫКИ ----------------");
            out.println("1. Список навыков");
            out.println("2. Создать навык");
            out.println("3. Изменить навык");
            out.println("4. Удалить навык");
            out.println("0. Назад");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printList("Навыки", client.getAllSkills());
                        break;
                    case "2":
                        actionCreateSkill();
                        break;
                    case "3":
                        actionUpdateSkill();
                        break;
                    case "4":
                        actionDeleteSkill();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionCreateSkill() {
        String name = askText("Название навыка");
        if (name == null) {
            return;
        }
        String category = askText("Категория навыка");
        if (category == null) {
            return;
        }
        Skill created = client.createSkill(name, category).get();
        out.println("Создан навык: " + created);
    }

    private void actionUpdateSkill() {
        UUID skillId = pickSkill("Выберите навык для изменения");
        if (skillId == null) {
            return;
        }
        Skill current = client.getSkillById(skillId).get();
        String name = askTextDefault("Новое название", current.getName());
        if (name == null) {
            return;
        }
        String category = askTextDefault("Новая категория", current.getCategory());
        if (category == null) {
            return;
        }
        Skill updated = client.updateSkill(skillId, name, category).get();
        out.println("Обновлён навык: " + updated);
    }

    private void actionDeleteSkill() {
        UUID skillId = pickSkill("Выберите навык для удаления");
        if (skillId == null) {
            return;
        }
        if (!confirm("Удалить навык?")) {
            out.println("Удаление отменено.");
            return;
        }
        client.deleteSkill(skillId);
        out.println("Навык удалён: " + skillId);
    }

    // ==================== 7. История ====================

    private void historyMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- ИСТОРИЯ ИЗМЕНЕНИЙ ----------------");
            out.println("1. Вся история");
            out.println("2. История по классу сущности");
            out.println("3. История по статусу (SUCCESS/FAULT)");
            out.println("4. История по идентификатору объекта");
            out.println("5. Найти запись истории по идентификатору");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        printHistory(client.getAllHistory());
                        break;
                    case "2":
                        actionHistoryByClass();
                        break;
                    case "3":
                        actionHistoryByStatus();
                        break;
                    case "4":
                        actionHistoryByObject();
                        break;
                    case "5":
                        actionHistoryById();
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionHistoryByClass() {
        out.println("Примеры классов: Department, Recruiter, Skill, Employee, EmployeeSkill, "
                + "Vacancy, VacancySkill, Application, Project, Assignment.");
        String className = askText("Простое имя класса");
        if (className == null) {
            return;
        }
        printHistory(client.getHistoryByClassName(className));
    }

    private void actionHistoryByStatus() {
        HistoryStatus status = askHistoryStatus();
        if (status == null) {
            return;
        }
        printHistory(client.getHistoryByStatus(status));
    }

    private void actionHistoryByObject() {
        out.println("Подсказка: UUID объекта можно скопировать из списка любого раздела.");
        String raw = askText("UUID объекта");
        if (raw == null) {
            return;
        }
        try {
            printHistory(client.getHistoryForObject(UUID.fromString(raw)));
        } catch (IllegalArgumentException ex) {
            out.println("Ошибка: некорректный UUID — " + raw);
        }
    }

    private void actionHistoryById() {
        UUID id = askUuid("UUID записи истории");
        if (id == null) {
            return;
        }
        Optional<HistoryContent> content = client.getHistoryById(id);
        if (content.isPresent()) {
            printHistory(java.util.Collections.singletonList(content.get()));
        } else {
            out.println("Запись истории не найдена.");
        }
    }

    private void printHistory(List<HistoryContent> history) {
        out.println("--- Записи истории (" + history.size() + ") ---");
        if (history.isEmpty()) {
            out.println("  (пусто)");
            return;
        }
        for (HistoryContent item : history) {
            out.println("  [" + item.getCreatedDate() + "] " + item.getStatus() + " "
                    + item.getClassName() + "." + item.getMethodName()
                    + " | id=" + item.getId() + " | actor=" + item.getActor()
                    + " | object=" + item.getObject());
        }
    }

    // ==================== 8. Сервис ====================

    private void serviceMenu() {
        while (running && !eof) {
            out.println();
            out.println("---------------- СЕРВИС, КОНФИГУРАЦИЯ, ФАЙЛЫ ----------------");
            out.println("1. Демонстрационный сценарий (demo)");
            out.println("2. Информация о системе и тест журналирования");
            out.println("3. Прочитать List<String> из конфигурации");
            out.println("4. Прочитать Map<Integer, String> из конфигурации");
            out.println("5. Прочитать файл и вернуть число байт (try/catch/finally)");
            out.println("6. Проверить текстовый файл (число строк и подстрока)");
            out.println("7. Показать все команды командного режима (help)");
            out.println("0. Назад в главное меню");
            String choice = prompt("Выберите действие: ");
            if (eof || choice == null) {
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1":
                        int code = CliRunner.run(new String[]{"demo"}, config);
                        out.println("Демонстрационный сценарий завершён, код=" + code);
                        break;
                    case "2":
                        client.logBasicSystemInfo();
                        out.println("Информация о системе записана в журнал (консоль и файл).");
                        break;
                    case "3":
                        actionConfigList();
                        break;
                    case "4":
                        actionConfigMap();
                        break;
                    case "5":
                        actionUploadFile();
                        break;
                    case "6":
                        actionLoadTextFile();
                        break;
                    case "7":
                        out.println("Все команды командного режима (java -jar target/itteamfinder.jar <команда> ...):");
                        printAllCommands();
                        out.println("Путь к конфигурации: -Dconfig.path=<файл> или environment.properties.");
                        out.println("Код возврата: 0 — успех, 1 — ошибка; в PowerShell: $LASTEXITCODE.");
                        break;
                    case "0":
                        return;
                    default:
                        out.println("Неизвестный пункт меню: " + choice);
                        break;
                }
            } catch (RuntimeException ex) {
                out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private void actionConfigList() {
        String key = askTextDefault("Ключ List<String>", "demo.planets");
        if (key == null) {
            return;
        }
        AppConfig source = chooseConfigSource();
        if (source == null) {
            return;
        }
        out.println("List<String> для ключа '" + key + "': " + source.getList(key));
    }

    private void actionConfigMap() {
        String key = askTextDefault("Ключ Map<Integer, String>", "demo.months");
        if (key == null) {
            return;
        }
        AppConfig source = chooseConfigSource();
        if (source == null) {
            return;
        }
        out.println("Map<Integer, String> для ключа '" + key + "': " + source.getIntKeyMap(key));
    }

    private AppConfig chooseConfigSource() {
        String file = askOptionalText("Путь к файлу конфигурации (Enter — текущая конфигурация)");
        if (eof) {
            return null;
        }
        if (file == null || file.isEmpty()) {
            return config;
        }
        return ConfigUtils.load(Paths.get(file));
    }

    private void actionUploadFile() {
        String file = askText("Путь к файлу");
        if (file == null) {
            return;
        }
        long bytes = client.uploadFile(file);
        out.println("Файл прочитан, количество байт: " + bytes);
    }

    private void actionLoadTextFile() {
        String file = askText("Путь к текстовому файлу");
        if (file == null) {
            return;
        }
        Integer expected = askOptionalInt("Ожидаемое количество строк (Enter — не проверять)");
        if (eof) {
            return;
        }
        String substring = askOptionalText("Обязательная подстрока (Enter — не проверять)");
        if (eof) {
            return;
        }
        List<String> lines = client.loadTextFile(file, expected == null ? -1 : expected, substring);
        out.println("Файл прочитан, строк: " + lines.size());
        for (String line : lines) {
            out.println("  " + line);
        }
    }

    // ==================== Вспомогательные методы ====================

    private String prompt(String text) {
        out.print(text);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                eof = true;
                return null;
            }
            return line.trim();
        } catch (IOException ex) {
            eof = true;
            out.println("Ошибка чтения ввода: " + ex.getMessage());
            return null;
        }
    }

    private String askText(String label) {
        String value = prompt(label + " (пусто — отмена): ");
        if (eof || value == null || value.isEmpty()) {
            return null;
        }
        return value;
    }

    private String askOptionalText(String label) {
        String value = prompt(label + ": ");
        if (eof || value == null) {
            return null;
        }
        return value.isEmpty() ? null : value;
    }

    private String askTextDefault(String label, String current) {
        String value = prompt(label + " [" + current + "]: ");
        if (eof || value == null) {
            return null;
        }
        return value.isEmpty() ? current : value;
    }

    private Integer askInt(String label, Integer defaultValue) {
        while (!eof) {
            String value = prompt(label + " (пусто — " + (defaultValue == null ? "отмена" : defaultValue) + "): ");
            if (eof || value == null || value.isEmpty()) {
                return defaultValue;
            }
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException ex) {
                out.println("Ожидалось целое число, повторите ввод.");
            }
        }
        return defaultValue;
    }

    private Integer askOptionalInt(String label) {
        while (!eof) {
            String value = prompt(label + ": ");
            if (eof || value == null || value.isEmpty()) {
                return null;
            }
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException ex) {
                out.println("Ожидалось целое число, повторите ввод.");
            }
        }
        return null;
    }

    private Integer askIntDefault(String label, int current) {
        return askInt(label + " [" + current + "]", current);
    }

    private Boolean askBoolean(String label, boolean defaultValue) {
        String value = prompt(label + " [" + (defaultValue ? "y" : "n") + "]: ");
        if (eof || value == null) {
            return null;
        }
        if (value.isEmpty()) {
            return defaultValue;
        }
        return isYes(value);
    }

    private boolean isYes(String value) {
        String normalized = value.trim().toLowerCase();
        return "y".equals(normalized) || "yes".equals(normalized) || "д".equals(normalized)
                || "да".equals(normalized) || "1".equals(normalized);
    }

    private boolean confirm(String question) {
        String answer = prompt(question + " (y/n): ");
        return !eof && answer != null && isYes(answer);
    }

    private LocalDate askDate(String label, LocalDate defaultValue) {
        while (!eof) {
            String value = prompt(label + (defaultValue == null ? "" : " [" + defaultValue + "]") + ": ");
            if (eof || value == null) {
                return null;
            }
            if (value.isEmpty()) {
                return defaultValue;
            }
            try {
                return LocalDate.parse(value);
            } catch (RuntimeException ex) {
                out.println("Ожидалась дата в формате YYYY-MM-DD, повторите ввод.");
            }
        }
        return null;
    }

    private UUID askUuid(String label) {
        while (!eof) {
            String value = prompt(label + " (пусто — отмена): ");
            if (eof || value == null || value.isEmpty()) {
                return null;
            }
            try {
                return UUID.fromString(value);
            } catch (IllegalArgumentException ex) {
                out.println("Ожидался UUID, повторите ввод.");
            }
        }
        return null;
    }

    private ApplicationStatus askApplicationStatus() {
        ApplicationStatus[] values = ApplicationStatus.values();
        out.println("Доступные статусы:");
        for (int i = 0; i < values.length; i++) {
            out.println("  " + (i + 1) + ") " + values[i]);
        }
        while (!eof) {
            String value = prompt("Выберите номер или имя статуса (пусто — отмена): ");
            if (eof || value == null || value.isEmpty()) {
                return null;
            }
            try {
                int index = Integer.parseInt(value);
                if (index >= 1 && index <= values.length) {
                    return values[index - 1];
                }
            } catch (NumberFormatException ignored) {
                // ниже пробуем разобрать как имя enum
            }
            try {
                return ApplicationStatus.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                out.println("Неизвестный статус, повторите ввод.");
            }
        }
        return null;
    }

    private HistoryStatus askHistoryStatus() {
        HistoryStatus[] values = HistoryStatus.values();
        out.println("Доступные статусы:");
        for (int i = 0; i < values.length; i++) {
            out.println("  " + (i + 1) + ") " + values[i]);
        }
        while (!eof) {
            String value = prompt("Выберите номер или имя статуса (пусто — отмена): ");
            if (eof || value == null || value.isEmpty()) {
                return null;
            }
            try {
                int index = Integer.parseInt(value);
                if (index >= 1 && index <= values.length) {
                    return values[index - 1];
                }
            } catch (NumberFormatException ignored) {
                // ниже пробуем разобрать как имя enum
            }
            try {
                return HistoryStatus.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                out.println("Неизвестный статус, повторите ввод.");
            }
        }
        return null;
    }

    private <T> UUID pickId(String title, List<T> items, Function<T, UUID> idFn, Function<T, String> labelFn) {
        out.println("--- " + title + " ---");
        if (items.isEmpty()) {
            out.println("Список пуст. Сначала создайте запись в соответствующем разделе.");
            return null;
        }
        for (int i = 0; i < items.size(); i++) {
            T item = items.get(i);
            out.println("  " + (i + 1) + ") " + labelFn.apply(item) + " [id=" + idFn.apply(item) + "]");
        }
        while (!eof) {
            String value = prompt("Введите номер или UUID (пусто — отмена): ");
            if (eof || value == null || value.isEmpty()) {
                return null;
            }
            try {
                int index = Integer.parseInt(value);
                if (index >= 1 && index <= items.size()) {
                    return idFn.apply(items.get(index - 1));
                }
            } catch (NumberFormatException ignored) {
                // ниже пробуем разобрать как UUID
            }
            try {
                return UUID.fromString(value);
            } catch (IllegalArgumentException ex) {
                out.println("Некорректный номер или UUID, повторите ввод.");
            }
        }
        return null;
    }

    private UUID pickDepartment(String title) {
        return pickId(title, client.getAllDepartments(), Department::getId,
                d -> d.getName() + " — " + d.getDescription());
    }

    private UUID pickRecruiter(String title) {
        return pickId(title, client.getAllRecruiters(), Recruiter::getId,
                r -> r.getFullName() + " <" + r.getEmail() + ">, " + r.getSpecialization());
    }

    private UUID pickSkill(String title) {
        return pickId(title, client.getAllSkills(), Skill::getId,
                s -> s.getName() + " (" + s.getCategory() + ")");
    }

    private UUID pickEmployee(String title) {
        return pickId(title, client.getAllEmployees(), Employee::getId,
                e -> e.getFullName() + " — " + e.getPosition() + ", опыт " + e.getExperienceYears() + " лет");
    }

    private UUID pickVacancy(String title) {
        return pickId(title, client.getAllVacancies(), Vacancy::getId,
                v -> v.getTitle() + " [" + v.getStatus() + "]");
    }

    private UUID pickApplication(String title) {
        return pickId(title, client.viewApplications(), Application::getId,
                a -> a.getStatus() + " от " + a.getCreatedAt() + ", вакансия " + vacancyTitle(a.getVacancyId())
                        + ", специалист " + employeeLabel(a.getEmployeeId()));
    }

    private UUID pickProject(String title) {
        return pickId(title, client.getAllProjects(), Project::getId,
                p -> p.getName() + " (" + p.getStartDate() + " — " + p.getEndDate() + ")");
    }

    private UUID pickEmployeeSkill(String title, List<EmployeeSkill> links) {
        return pickId(title, links, EmployeeSkill::getId,
                link -> "сотрудник " + employeeLabel(link.getEmployeeId()) + ", навык "
                        + skillName(link.getSkillId()) + ", уровень " + link.getProficiencyLevel()
                        + ", опыт " + link.getExperienceMonths() + " мес.");
    }

    private UUID pickVacancyRequirement(String title, List<VacancySkill> requirements) {
        return pickId(title, requirements, VacancySkill::getId,
                req -> "навык " + skillName(req.getSkillId()) + ", требуемый уровень " + req.getRequiredLevel());
    }

    private UUID pickAssignment(String title, List<Assignment> assignments) {
        return pickId(title, assignments, Assignment::getId,
                a -> "проект " + projectName(a.getProjectId()) + ", сотрудник "
                        + employeeLabel(a.getEmployeeId()) + ", роль " + a.getRole()
                        + ", период " + a.getStartDate() + " — " + a.getEndDate());
    }

    private void printList(String title, List<?> items) {
        out.println("--- " + title + " (" + items.size() + ") ---");
        if (items.isEmpty()) {
            out.println("  (пусто)");
            return;
        }
        for (Object item : items) {
            out.println("  " + item);
        }
    }

    private void printVacancyRequirements(UUID vacancyId) {
        List<VacancySkill> requirements = client.getVacancyRequirements(vacancyId);
        out.println("--- Требования вакансии '" + vacancyTitle(vacancyId) + "' (" + requirements.size() + ") ---");
        if (requirements.isEmpty()) {
            out.println("  (требования не заданы)");
            return;
        }
        for (VacancySkill req : requirements) {
            out.println("  " + req + " | навык: " + skillName(req.getSkillId())
                    + ", требуемый уровень: " + req.getRequiredLevel());
        }
    }

    private void printEmployeeSkills(UUID employeeId) {
        List<EmployeeSkill> links = client.getEmployeeSkillsByEmployee(employeeId);
        out.println("--- Навыки специалиста '" + employeeLabel(employeeId) + "' (" + links.size() + ") ---");
        if (links.isEmpty()) {
            out.println("  (навыки не указаны)");
            return;
        }
        for (EmployeeSkill link : links) {
            out.println("  " + link + " | навык: " + skillName(link.getSkillId())
                    + ", уровень: " + link.getProficiencyLevel()
                    + ", опыт: " + link.getExperienceMonths() + " мес.");
        }
    }

    private String departmentLabel(UUID id) {
        if (id == null) {
            return "";
        }
        return client.getDepartmentById(id).map(Department::getName).orElse(id.toString());
    }

    private String skillName(UUID id) {
        if (id == null) {
            return "";
        }
        return client.getSkillById(id).map(Skill::getName).orElse(id.toString());
    }

    private String employeeLabel(UUID id) {
        if (id == null) {
            return "";
        }
        return client.getEmployeeById(id).map(Employee::getFullName).orElse(id.toString());
    }

    private String vacancyTitle(UUID id) {
        if (id == null) {
            return "";
        }
        return client.getVacancyById(id).map(Vacancy::getTitle).orElse(id.toString());
    }

    private String projectName(UUID id) {
        if (id == null) {
            return "";
        }
        return client.getProjectById(id).map(Project::getName).orElse(id.toString());
    }

    // ==================== Справка по всем командам ====================

    private boolean handleCommandReference(String choice) {
        String normalized = choice == null ? "" : choice.trim().toLowerCase();
        if ("9".equals(normalized) || "help".equals(normalized) || "-h".equals(normalized)
                || "--help".equals(normalized) || "справка".equals(normalized)) {
            printAllCommands();
            return true;
        }
        return false;
    }

    private void printAllCommands() {
        out.println("Интерактивное меню: java -jar target/itteamfinder.jar (без аргументов)");
        out.println("Командный режим:   java -jar target/itteamfinder.jar <команда> [--параметр=значение ...]");
        out.println("Команды:");
        out.println("  help                                      — эта справка");
        out.println("  system-info                               — информация о системе и тест журналирования");
        out.println("  demo                                      — полный демонстрационный сценарий");
        out.println("  list-specialists | list-departments | list-vacancies | list-applications");
        out.println("  create-department --name=... [--description=...]");
        out.println("  create-skill --name=... [--category=...]");
        out.println("  create-employee --full-name=... --email=... --position=... "
                + "--experience-years=... --department-id=...");
        out.println("  create-vacancy --title=... --description=... --recruiter-id=...");
        out.println("  view-specialist --employee-id=...");
        out.println("  sort-specialists --field=fullName|position|experienceYears --ascending=true|false");
        out.println("  filter-specialists [--position=...] [--min-experience=...] [--department-id=...]");
        out.println("  search-specialists [--name-part=...] [--position=...] [--min-experience=...] "
                + "[--skill-id=...] [--min-level=...]");
        out.println("  select-candidates --vacancy-id=...");
        out.println("  search-by-vacancy --vacancy-id=...");
        out.println("  form-team --project-id=... --employee-id=... --role=... "
                + "[--start-date=YYYY-MM-DD] [--end-date=YYYY-MM-DD]");
        out.println("  history [--class=...] [--status=SUCCESS|FAULT]");
        out.println("  config-list --key=... [--file=...]");
        out.println("  config-map --key=... [--file=...]");
        out.println("  upload-file --file=...");
        out.println("  load-text-file --file=... [--expected-lines=...] [--substring=...]");
        out.println("Путь к конфигурации: -Dconfig.path=<файл> или environment.properties.");
    }
}
