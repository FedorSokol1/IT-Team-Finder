package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.api.cli.CliMenu;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты интерактивного консольного меню IT Team Finder.
 */
class CliMenuTest extends TestBase {

    private String runMenu(String... lines) {
        String input = String.join("\n", lines) + "\n";
        StringWriter buffer = new StringWriter();
        int code = CliMenu.run(config, new BufferedReader(new StringReader(input)),
                new PrintWriter(buffer, true));
        assertEquals(0, code);
        return buffer.toString();
    }

    @Test
    void exitAndUnknownMenuItemWork() {
        String output = runMenu("99", "9", "0");
        assertTrue(output.contains("Неизвестный пункт меню: 99") && output.contains("create-department"));
        assertTrue(output.contains("Работа приложения завершена."));
    }

    @Test
    void fullUseCaseScenarioWorksThroughMenu() {
        String output = runMenu(
                // Справочники: подразделение
                "6", "1", "2", "Backend", "Серверная разработка", "0",
                // Рекрутер
                "2", "2", "Иванова Мария", "recruiter@example.com", "IT-рекрутинг", "0",
                // Навыки
                "3", "2", "Java", "Языки",
                "2", "SQL", "Базы данных",
                "2", "Spring", "Фреймворки", "0",
                "0",
                // Специалист и его навыки
                "1", "6", "1", "Петров Алексей", "petrov@example.com", "Backend-разработчик", "5",
                "9", "2", "1", "1", "5", "60",
                "2", "1", "2", "4", "48", "0",
                // Поиск специалистов по навыку и опыту
                "5", "", "", "2", "y", "1", "3",
                "0",
                // Вакансия и требования
                "2", "3", "1", "Backend-разработчик (Java)", "Разработка микросервисов",
                "8", "1", "1", "4",
                "8", "1", "2", "3",
                "0",
                // Подбор кандидатов
                "3", "1", "1", "2", "1", "0",
                // Отклик и смена статуса
                "4", "5", "1", "1", "1",
                "6", "1", "2",
                "6", "1", "3",
                "3", "1", "0",
                // Проект и команда
                "5", "2", "Портал", "Разработка портала", "", "",
                "5", "1", "1", "Техлид", "", "",
                "6", "1", "0",
                // История
                "7", "1", "3", "1", "0",
                "0");
        assertTrue(output.contains("Создано подразделение:"));
        assertTrue(output.contains("Создан рекрутер:"));
        assertTrue(output.contains("Создан навык:"));
        assertTrue(output.contains("Создан специалист:"));
        assertTrue(output.contains("Добавлен навык специалисту:"));
        assertTrue(output.contains("Результаты поиска специалистов (1)"));
        assertTrue(output.contains("Создана вакансия:"));
        assertTrue(output.contains("Добавлено требование вакансии:"));
        assertTrue(output.contains("Подобранные кандидаты (1)"));
        assertTrue(output.contains("Петров Алексей — 100.0%"));
        assertTrue(output.contains("Специалисты, полностью соответствующие требованиям (1)"));
        assertTrue(output.contains("Создан отклик:"));
        assertTrue(output.contains("Статус отклика изменён:"));
        assertTrue(output.contains("Детали отклика:"));
        assertTrue(output.contains("Создан проект:"));
        assertTrue(output.contains("Сотрудник назначен на проект:"));
        assertTrue(output.contains("Команда проекта (1)"));
        assertTrue(output.contains("Записи истории"));
    }
}
