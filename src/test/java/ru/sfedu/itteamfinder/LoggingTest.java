package ru.sfedu.itteamfinder;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.ConsoleAppender;
import org.apache.logging.log4j.core.appender.RollingFileAppender;
import org.apache.logging.log4j.core.appender.rolling.CompositeTriggeringPolicy;
import org.apache.logging.log4j.core.appender.rolling.DefaultRolloverStrategy;
import org.apache.logging.log4j.core.appender.rolling.RolloverStrategy;
import org.apache.logging.log4j.core.appender.rolling.SizeBasedTriggeringPolicy;
import org.apache.logging.log4j.core.appender.rolling.TriggeringPolicy;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты лабораторной работы по журналированию Log4j2:
 * консольное приложение и файл с ограничением размера 500 КБ.
 */
class LoggingTest extends TestBase {

    @Test
    void log4jConfigurationContainsConsoleAndRollingFile() {
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration configuration = context.getConfiguration();
        assertNotNull(configuration.getConfigurationSource().getLocation(),
                "Конфигурация Log4j2 должна загружаться из файла");
        assertTrue(configuration.getConfigurationSource().getLocation().toString().endsWith("log4j2.properties"),
                "Основной конфигурацией должен быть файл log4j2.properties");
        ConsoleAppender console = configuration.getAppender("Console");
        assertNotNull(console, "Должен быть настроен консольный аппендер");
        assertEquals("SYSTEM_OUT", console.getTarget().toString(), "Консольный аппендер должен писать в System.out");
        RollingFileAppender rolling = configuration.getAppender("RollingFile");
        assertNotNull(rolling, "Должен быть настроен RollingFileAppender");
        TriggeringPolicy triggeringPolicy = rolling.getManager().getTriggeringPolicy();
        SizeBasedTriggeringPolicy sizePolicy = null;
        if (triggeringPolicy instanceof SizeBasedTriggeringPolicy) {
            sizePolicy = (SizeBasedTriggeringPolicy) triggeringPolicy;
        } else if (triggeringPolicy instanceof CompositeTriggeringPolicy) {
            for (TriggeringPolicy nested : ((CompositeTriggeringPolicy) triggeringPolicy).getTriggeringPolicies()) {
                if (nested instanceof SizeBasedTriggeringPolicy) {
                    sizePolicy = (SizeBasedTriggeringPolicy) nested;
                    break;
                }
            }
        }
        assertNotNull(sizePolicy, "Политика прокрутки должна ограничивать размер файла");
        assertTrue(sizePolicy.getMaxFileSize() <= 500 * 1024,
                "Размер журнального файла не должен превышать 500 КБ");
        RolloverStrategy rolloverStrategy = rolling.getManager().getRolloverStrategy();
        assertTrue(rolloverStrategy instanceof DefaultRolloverStrategy,
                "Должна использоваться стратегия прокрутки DefaultRolloverStrategy");
        assertEquals(2, ((DefaultRolloverStrategy) rolloverStrategy).getMaxIndex(),
                "Должно храниться не более двух архивных копий журнального файла");
        LoggerConfig appLogger = configuration.getLoggerConfig("ru.sfedu.itteamfinder");
        assertEquals(Level.DEBUG, appLogger.getLevel(),
                "Уровень журналирования приложения должен включать DEBUG, INFO и ERROR");
    }

    @Test
    void constructorWritesStartingMessageToFile() throws Exception {
        Path logFile = Paths.get("logs", "itteamfinder.log");
        assertTrue(Files.exists(logFile), "Журнальный файл logs/itteamfinder.log должен быть создан");
        String content = new String(Files.readAllBytes(logFile), StandardCharsets.UTF_8);
        assertTrue(content.contains("ItTeamFinderClient[0]: starting application........."),
                "Конструктор клиента должен записывать стартовое DEBUG-сообщение в журнал");
    }

    @Test
    void logBasicSystemInfoWritesToFile() throws Exception {
        client.logBasicSystemInfo();
        Path logFile = Paths.get("logs", "itteamfinder.log");
        assertTrue(Files.exists(logFile), "Журнальный файл logs/itteamfinder.log должен быть создан");
        String content = new String(Files.readAllBytes(logFile), StandardCharsets.UTF_8);
        assertTrue(content.contains("Launching the application..."), "В журнале должна быть стартовая запись");
        assertTrue(content.contains("Operating System:"), "В журнале должна быть информация об ОС");
        assertTrue(content.contains("JRE:"), "В журнале должна быть информация о JRE");
        assertTrue(content.contains("Java Launched From:"), "В журнале должен быть путь к Java");
        assertTrue(content.contains("Class Path:"), "В журнале должен быть class path");
        assertTrue(content.contains("Library Path:"), "В журнале должен быть library path");
        assertTrue(content.contains("User Home Directory:"), "В журнале должен быть домашний каталог");
        assertTrue(content.contains("User Working Directory:"), "В журнале должен быть рабочий каталог");
        assertTrue(content.contains("Test INFO logging."), "В журнале должна быть тестовая INFO-запись");
    }

    @Test
    void debugAndErrorMessagesAreLogged() throws Exception {
        client.getAllDepartments();
        try {
            client.createDepartment("", "описание");
        } catch (RuntimeException expected) {
            // Ожидаемая ошибка валидации должна попасть в журнал на уровне ERROR.
        }
        Path logFile = Paths.get("logs", "itteamfinder.log");
        String content = new String(Files.readAllBytes(logFile), StandardCharsets.UTF_8);
        assertTrue(content.contains("viewSpecialists") || content.contains("DataProviderRegistry")
                        || content.contains("InMemoryDataProvider"),
                "В журнале должны присутствовать отладочные сообщения");
        assertTrue(content.contains("ERROR"), "В журнале должны присутствовать сообщения об ошибках");
    }
}
