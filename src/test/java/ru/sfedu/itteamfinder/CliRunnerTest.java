package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.api.cli.CliRunner;
import ru.sfedu.itteamfinder.config.AppConfig;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Дымовые тесты консольного интерфейса (CLI).
 */
class CliRunnerTest extends TestBase {

    @Test
    void helpAndConfigCommandsReturnSuccess() {
        assertEquals(0, CliRunner.run(new String[0], config));
        assertEquals(0, CliRunner.run(new String[]{"help"}, config));
        assertEquals(0, CliRunner.run(new String[]{"config-list", "--key=demo.planets"}, config));
        assertEquals(0, CliRunner.run(new String[]{"config-map", "--key=demo.months"}, config));
    }

    @Test
    void unknownCommandAndMissingArgumentReturnError() {
        assertEquals(1, CliRunner.run(new String[]{"unknown-command"}, config));
        assertEquals(1, CliRunner.run(new String[]{"create-department", "--name="}, config));
        assertEquals(1, CliRunner.run(new String[]{"view-specialist", "--employee-id=not-a-uuid"}, config));
    }

    @Test
    void demoScenarioRunsWithoutErrors() {
        assertEquals(0, CliRunner.run(new String[]{"demo"}, config));
    }

    @Test
    void cliCrudCommandsPersistDataInCsvStorage() {
        Map<String, String> values = new LinkedHashMap<>(config.asMap());
        values.put(Constants.STORAGE_TYPE, "csv");
        AppConfig csvConfig = new AppConfig(values);
        assertEquals(0, CliRunner.run(new String[]{"create-department", "--name=Backend",
                "--description=Серверная разработка"}, csvConfig));
        assertEquals(0, CliRunner.run(new String[]{"list-departments"}, csvConfig));
        assertEquals(0, CliRunner.run(new String[]{"history", "--status=SUCCESS"}, csvConfig));
        assertEquals(0, CliRunner.run(new String[]{"history", "--class=Department"}, csvConfig));
        assertEquals(0, CliRunner.run(new String[]{"search-specialists", "--position=Backend-разработчик"},
                csvConfig));
        assertEquals(0, CliRunner.run(new String[]{"system-info"}, csvConfig));
    }

    @Test
    void fileCommandsReturnSuccessAndErrorCodes() throws Exception {
        java.nio.file.Path file = tempDir.resolve("cli.txt");
        java.nio.file.Files.write(file, "Первая строка\nВторая строка\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(0, CliRunner.run(new String[]{"upload-file", "--file=" + file}, config));
        assertEquals(0, CliRunner.run(new String[]{"load-text-file", "--file=" + file,
                "--expected-lines=2", "--substring=Вторая"}, config));
        assertEquals(1, CliRunner.run(new String[]{"load-text-file", "--file=" + file,
                "--expected-lines=5"}, config));
        assertEquals(1, CliRunner.run(new String[]{"upload-file", "--file=" + tempDir.resolve("absent.txt")},
                config));
    }
}
