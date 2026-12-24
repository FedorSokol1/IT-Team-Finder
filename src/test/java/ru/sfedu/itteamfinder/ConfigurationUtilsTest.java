package ru.sfedu.itteamfinder;

import org.junit.jupiter.api.Test;
import ru.sfedu.itteamfinder.config.AppConfig;
import ru.sfedu.itteamfinder.config.ConfigFormat;
import ru.sfedu.itteamfinder.config.ConfigUtils;
import ru.sfedu.itteamfinder.config.PropertiesConfigUtils;
import ru.sfedu.itteamfinder.config.XmlConfigUtils;
import ru.sfedu.itteamfinder.config.YamlConfigUtils;
import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты лабораторной работы «Настройка переменных окружения»:
 * чтение List&lt;String&gt; (планеты) и Map&lt;Integer, String&gt; (месяцы)
 * из файлов форматов properties, yml и xml.
 */
class ConfigurationUtilsTest extends TestBase {

    private static final List<String> PLANETS = Arrays.asList("Земля", "Сатурн", "Марс", "Венера");
    private static final Path RESOURCES = Paths.get("src", "main", "resources");

    @Test
    void propertiesListAndMapAreRead() {
        Path path = RESOURCES.resolve("environment.properties");
        List<String> planets = PropertiesConfigUtils.readList(path, Constants.DEMO_PLANETS);
        Map<Integer, String> months = PropertiesConfigUtils.readMap(path, Constants.DEMO_MONTHS);
        assertEquals(PLANETS, planets);
        assertEquals(12, months.size());
        assertEquals("Январь", months.get(1));
        assertEquals("Декабрь", months.get(12));
        assertEquals("Июнь", months.get(6));
    }

    @Test
    void yamlListAndMapAreRead() {
        Path path = RESOURCES.resolve("environment.yml");
        List<String> planets = YamlConfigUtils.readList(path, Constants.DEMO_PLANETS);
        Map<Integer, String> months = YamlConfigUtils.readMap(path, Constants.DEMO_MONTHS);
        assertEquals(PLANETS, planets);
        assertEquals(12, months.size());
        assertEquals("Январь", months.get(1));
        assertEquals("Декабрь", months.get(12));
    }

    @Test
    void xmlListAndMapAreRead() {
        Path path = RESOURCES.resolve("environment.xml");
        List<String> planets = XmlConfigUtils.readList(path, Constants.DEMO_PLANETS);
        Map<Integer, String> months = XmlConfigUtils.readMap(path, Constants.DEMO_MONTHS);
        assertEquals(PLANETS, planets);
        assertEquals(12, months.size());
        assertEquals("Январь", months.get(1));
        assertEquals("Декабрь", months.get(12));
    }

    @Test
    void allFormatsProvideSameStorageParameters() {
        for (String fileName : Arrays.asList("environment.properties", "environment.yml", "environment.xml")) {
            AppConfig config = ConfigUtils.load(RESOURCES.resolve(fileName));
            assertEquals("csv", config.getStorageType(), fileName);
            assertEquals("hsqldb", config.getString(Constants.DB_PLATFORM, ""), fileName);
            assertEquals("mongo", config.getString(Constants.HISTORY_TYPE, ""), fileName);
            assertEquals("SA", config.getString(Constants.DB_USER, ""), fileName);
        }
    }

    @Test
    void configPathSystemPropertyIsUsed() throws Exception {
        Path custom = tempDir.resolve("custom.properties");
        Files.write(custom, ("storage.type=xml\n"
                + "demo.planets=" + String.join(",", PLANETS) + "\n"
                + "demo.months.1=Январь\n"
                + "demo.months.2=Февраль\n").getBytes(StandardCharsets.UTF_8));
        String oldValue = System.getProperty(Constants.CONFIG_PATH_PROPERTY);
        try {
            System.setProperty(Constants.CONFIG_PATH_PROPERTY, custom.toString());
            AppConfig loaded = ConfigUtils.loadDefault();
            assertEquals("xml", loaded.getStorageType());
            assertEquals(PLANETS, loaded.getList(Constants.DEMO_PLANETS));
            assertEquals("Февраль", loaded.getIntKeyMap(Constants.DEMO_MONTHS).get(2));
        } finally {
            if (oldValue == null) {
                System.clearProperty(Constants.CONFIG_PATH_PROPERTY);
            } else {
                System.setProperty(Constants.CONFIG_PATH_PROPERTY, oldValue);
            }
        }
    }

    @Test
    void typedGettersAndDefaultsWork() {
        AppConfig config = new AppConfig(java.util.Collections.singletonMap("number", "42"));
        assertEquals(42, config.getInt("number", 0));
        assertEquals(7, config.getInt("missing", 7));
        assertTrue(config.getBoolean("missing", true));
        assertEquals("fallback", config.getString("missing", "fallback"));
        assertFalse(config.hasKey("absent"));
        assertEquals("42", config.getRequiredString("number"));
        assertThrows(ConfigurationException.class, () -> config.getRequiredString("absent"));
    }

    @Test
    void formatDetectionByExtensionWorks() {
        assertEquals(ConfigFormat.PROPERTIES, ConfigFormat.detect(Paths.get("environment.properties")));
        assertEquals(ConfigFormat.PROPERTIES, ConfigFormat.detect(Paths.get("environment.property")));
        assertEquals(ConfigFormat.YAML, ConfigFormat.detect(Paths.get("environment.yml")));
        assertEquals(ConfigFormat.YAML, ConfigFormat.detect(Paths.get("environment.yaml")));
        assertEquals(ConfigFormat.XML, ConfigFormat.detect(Paths.get("environment.xml")));
    }

    @Test
    void missingConfigFileThrowsConfigurationException() {
        assertThrows(ConfigurationException.class,
                () -> ConfigUtils.load(tempDir.resolve("absent.properties")));
    }

    @Test
    void unsupportedExtensionThrowsConfigurationException() {
        assertThrows(ConfigurationException.class, () -> ConfigUtils.load(tempDir.resolve("environment.txt")));
    }

    @Test
    void malformedXmlThrowsConfigurationException() throws Exception {
        Path broken = tempDir.resolve("broken.xml");
        Files.write(broken, "<config><property name=\"x\"".getBytes(StandardCharsets.UTF_8));
        assertThrows(ConfigurationException.class, () -> XmlConfigUtils.load(broken));
    }

    @Test
    void invalidIntegerParameterThrowsConfigurationException() {
        Path path = tempDir.resolve("bad.properties");
        try {
            Files.write(path, "port=not-a-number\n".getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        AppConfig config = PropertiesConfigUtils.load(path);
        assertThrows(ConfigurationException.class, () -> config.getInt("port", 0));
    }
}
