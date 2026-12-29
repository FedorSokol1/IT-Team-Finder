Лабораторная работа №3. Настройка переменных окружения (properties, YAML, XML)
Проект: IT Team Finder (подбор IT-специалистов и формирование проектных команд)
Выполнил: Соколовский Ф. А.

Состав комплекта для сдачи
--------------------------
1. Lab3_Report_Sokolovskiy.docx  — отчёт по ЛР3 (титульный лист, ТЗ, архитектура
                                    подсистемы конфигурации, разбор трёх форматов,
                                    листинги, тесты, проверка CLI, заключение)
2. Lab3_Report_Sokolovskiy.pdf   — тот же отчёт в PDF
3. Lab3_Code_Defense_Guide.docx / .pdf — гайд для защиты: что требуется, как
                                    работает, пошаговый показ (шаги 1–10),
                                    ответы на частые вопросы, термины,
                                    troubleshooting
4. environment.properties        — основная конфигурация (properties)
5. environment.property          — альтернативное расширение .property (properties)
6. environment.yml               — эквивалентная конфигурация YAML
7. environment.xml               — эквивалентная конфигурация XML
8. pom.xml                       — конфигурация Maven-проекта (Jackson, Log4j 2,
                                    JUnit 5, сборка fat JAR)
9. config_source/ru/sfedu/itteamfinder/config/*.java
                                  — классы подсистемы конфигурации: ConfigFormat,
                                    ConfigReader, PropertiesConfigReader,
                                    YamlConfigReader, XmlConfigReader, ConfigUtils,
                                    AppConfig и фасады *ConfigUtils
10. cli_source/ru/sfedu/itteamfinder/api/cli/CliRunner.java
                                  — команды config-list и config-map
11. test_source/ru/sfedu/itteamfinder/ConfigurationUtilsTest.java
                                  — 11 тестов JUnit 5 по настройке конфигурации
12. test_source/ru/sfedu/itteamfinder/TestBase.java
                                  — базовый класс тестов (tempDir и др.)
13. config_scheme.png / .puml    — схема загрузки и использования переменных
                                    окружения
14. examples/                     — примеры фактического вывода CLI, справки,
                                    ошибок и фрагмент вывода mvn clean test
15. readme.txt                    — данный файл

Что показывает студент на защите ЛР3
------------------------------------
- Три согласованных файла конфигурации: environment.properties, environment.yml,
  environment.xml — один и тот же набор параметров в разных форматах.
  В проекте environment.properties, environment.yml и environment.xml лежат
  в корне и дублируются в src/main/resources (попадают в fat JAR);
  environment.property лежит в корне проекта.
- ConfigFormat.detect(Path): .properties/.property -> PROPERTIES,
  .yml/.yaml -> YAML, .xml -> XML; иначе ConfigurationException.
- ConfigUtils.load(Path): проверяет существование файла, выбирает ридер
  и возвращает AppConfig. ConfigUtils.loadDefault(): -Dconfig.path, затем
  environment.properties, затем environment.property, затем classpath.
- PropertiesConfigReader читает файл через java.util.Properties в UTF-8.
  YamlConfigReader использует Jackson YAMLFactory и рекурсивно уплощает
  JsonNode (объекты через точку, массивы через [i]).
  XmlConfigReader использует DOM, поддерживает property/list/map и запрещает
  DOCTYPE и внешние сущности (защита от XXE).
- AppConfig: getString, getRequiredString, getInt, getBoolean, getList,
  getIntKeyMap, hasKey, asMap. getList читает либо строку через запятую
  (properties), либо ключи key[0], key[1], ... (YAML/XML). getIntKeyMap
  собирает ключи key.N, преобразует N в Integer и сортирует по возрастанию
  через TreeMap.
- CLI: config-list --key=... [--file=...] и config-map --key=... [--file=...].
  Без --file используется конфигурация, загруженная при старте; с --file
  указанный файл загружается через ConfigUtils.load.
- 11 тестов ConfigurationUtilsTest: propertiesListAndMapAreRead,
  yamlListAndMapAreRead, xmlListAndMapAreRead,
  allFormatsProvideSameStorageParameters, configPathSystemPropertyIsUsed,
  typedGettersAndDefaultsWork, formatDetectionByExtensionWorks,
  missingConfigFileThrowsConfigurationException,
  unsupportedExtensionThrowsConfigurationException,
  malformedXmlThrowsConfigurationException,
  invalidIntegerParameterThrowsConfigurationException.
  Всего в проекте 97 тестов JUnit 5, все проходят.

Сборка и запуск
---------------
Команды выполняются из корня проекта ITTeamFinder (где лежит pom.xml):

  mvn clean test
  mvn clean package
  java -jar target/itteamfinder.jar help

Чтение коллекций из файлов (короткие пути — файлы лежат рядом с pom.xml):

  java -jar target/itteamfinder.jar config-list --key=demo.planets --file=environment.yml
  java -jar target/itteamfinder.jar config-map --key=demo.months --file=environment.xml
  java -jar target/itteamfinder.jar config-list --key=demo.planets --file=environment.properties

Путь системным свойством JVM (-Dconfig.path ставится ДО -jar; в PowerShell
аргумент со свойством удобно заключать в кавычки):

  java "-Dconfig.path=environment.yml" -jar target/itteamfinder.jar config-list --key=demo.planets
  java "-Dconfig.path=environment.xml" -jar target/itteamfinder.jar config-map --key=demo.months
  java "-Dconfig.path=environment.properties" -jar target/itteamfinder.jar config-list --key=demo.planets

Ожидаемые результаты:
- список demo.planets: [Земля, Сатурн, Марс, Венера];
- карта demo.months: {1=Январь, 2=Февраль, 3=Март, 4=Апрель, 5=Май, 6=Июнь,
  7=Июль, 8=Август, 9=Сентябрь, 10=Октябрь, 11=Ноябрь, 12=Декабрь};
- код возврата успешных команд — 0.

Ошибочные ситуации (код возврата 1, ConfigurationException):
  java "-Dconfig.path=missing.properties" -jar target/itteamfinder.jar config-list --key=demo.planets
  java -jar target/itteamfinder.jar config-list --key=demo.planets --file=README.md
  java -jar target/itteamfinder.jar config-list --file=environment.properties

Неизвестный ключ в существующем файле — не ошибка (пустой список, код 0):
  java -jar target/itteamfinder.jar config-list --key=no.such.key --file=environment.properties

Примечания:
- Если команда java не найдена, используйте полный путь к java.exe или
  переменную $env:JAVA_HOME.
- В проекте Log4j 2 пишет INFO и ERROR в stdout (ConsoleAppender, SYSTEM_OUT),
  поэтому сообщения об ошибках видны в стандартном выводе; код возврата
  проверяется через $LASTEXITCODE в PowerShell.
- Тесты конфигурации не требуют MongoDB или MySQL: они читают только файлы.
- Для environment.property используется то же содержимое, что и для
  environment.properties (альтернативное расширение .property).
- Полный проект IT Team Finder с исходным кодом, тестами и остальными
  лабораторными работами находится в папке проекта ITTeamFinder.

Состав examples/
----------------
console_config_list_yaml.txt — config-list из YAML и properties
console_config_map_xml.txt   — config-map из XML
console_config_path.txt      — три запуска с -Dconfig.path
console_errors.txt           — отсутствующий файл, плохое расширение,
                               отсутствие --key, неизвестный ключ
console_help_config.txt      — фрагмент справки help с config-list/config-map
maven_test_summary.txt       — фрагмент реального вывода mvn clean test
cli_verification.txt         — сводная таблица всех проверенных запусков
