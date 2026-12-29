# IT Team Finder

Учебный проект по дисциплине «Архитектура информационных систем»: Java-библиотека и консольное приложение для подбора IT-специалистов и формирования проектных команд.

## Возможности

- ведение справочников подразделений, рекрутеров, навыков, специалистов и их навыков;
- ведение вакансий, требований к вакансиям и откликов с контролем допустимых переходов статусов;
- проекты и назначения сотрудников на проекты с контролем ролей и сроков;
- просмотр, сортировка, фильтрация и многофакторный поиск специалистов;
- подбор кандидатов на вакансию с объяснимой балльной оценкой (0–100 баллов);
- хранение данных в CSV, XML, реляционной БД (HSQLDB/MySQL/PostgreSQL) или в памяти;
- история изменений в MongoDB (с автоматическим резервным хранением в памяти при недоступности MongoDB) и её преобразование в JSON/Map;
- конфигурация в форматах `.properties`, `.yml`, `.xml` (включая `List<String>` и `Map<Integer, String>`);
- журналирование Log4j2: консоль + прокручиваемый файл не более 500 КБ (до 2 архивных копий), конфигурация `log4j2.properties` и `log4j2.xml`;
- обработка ошибок с демонстрацией `try/catch/finally` на файловых операциях;
- интерактивное консольное меню (запуск без аргументов), покрывающее все варианты использования диаграммы прецедентов, и командный режим CLI;
- 99 модульных и интеграционных тестов JUnit 5 (позитивные и негативные сценарии).

## Требования

- JRE 8 или выше для запуска; JDK 11+ и Maven 3.8+ для сборки (`--release 8`, байткод Java 8);

## Сборка

```bash
mvn clean test          # компиляция и запуск всех тестов
mvn clean package       # сборка исполняемого JAR: target/itteamfinder.jar
```

## Запуск

```bash
java -jar target/itteamfinder.jar            # интерактивное меню (без аргументов)
java -jar target/itteamfinder.jar help       # справка по командному режиму
java -jar target/itteamfinder.jar demo
java -Dconfig.path=environment.properties -jar target/itteamfinder.jar list-specialists
```

### Интерактивное меню

Запуск без аргументов открывает пошаговое меню (`CliMenu`). Оно включает разделы:

1. **Специалисты** — просмотр, карточка, сортировка, фильтрация, поиск, создание/изменение/удаление, навыки специалиста.
2. **Вакансии и требования** — создание, редактирование, закрытие, удаление вакансий, работа с требованиями.
3. **Подбор кандидатов** — оценка соответствия кандидатов и поиск по требованиям вакансии.
4. **Отклики** — просмотр, фильтр по статусу, детали, создание, смена статуса, удаление.
5. **Проекты и команды** — проекты, назначения сотрудников, состав команды.
6. **Справочники** — подразделения, рекрутеры, навыки.
7. **История изменений** — все записи, фильтры по классу/статусу/объекту, поиск по id.
8. **Сервис** — демо-сценарий, системная информация, конфигурация, файловые операции, полный список команд CLI (пункт 9 главного меню или `help`).
0. **Выход**.

В меню действует единый ввод: пустой ввод обычно отменяет действие, для подтверждений используется `y/n`, а элементы списков выбираются по номеру или UUID. Ошибки валидации перехватываются и выводятся сообщением, не завершая работу меню.

По умолчанию конфигурация ищется в файле `environment.properties` в рабочем каталоге, затем в `environment.property`, затем в classpath. Путь можно явно задать системным свойством `-Dconfig.path=<файл>` (поддерживаются `.properties`, `.property`, `.yml`, `.yaml`, `.xml`).

Примеры:

```bash
# Конфигурация в YAML и XML
java -Dconfig.path=src/main/resources/environment.yml -jar target/itteamfinder.jar config-list --key=demo.planets
java -Dconfig.path=src/main/resources/environment.xml -jar target/itteamfinder.jar config-map --key=demo.months
java -jar target/itteamfinder.jar config-list --key=demo.planets --file=src/main/resources/environment.yml
java -jar target/itteamfinder.jar config-map --key=demo.months --file=src/main/resources/environment.xml

# Демонстрация try/catch/finally
java -jar target/itteamfinder.jar upload-file --file=pom.xml
java -jar target/itteamfinder.jar load-text-file --file=pom.xml --expected-lines=10 --substring=artifactId

# История изменений
java -Dconfig.path=environment.properties -jar target/itteamfinder.jar history --status=SUCCESS
```

### Поддержка PostgreSQL

По умолчанию проект настроен на работу с **HSQLDB** (файловый режим), но поддерживает **PostgreSQL**.

**Для переключения на PostgreSQL:**

1. Убедитесь, что PostgreSQL запущен и база данных `itteamfinder` создана
2. Используйте конфигурационный файл `environment.properties` (или `.yml`, `.xml`) с настройками:
   - `db.platform=postgres`
   - `db.url=jdbc:postgresql://localhost:5432/itteamfinder`
   - `db.user=postgres` (или ваш пользователь)
   - `db.password=` (ваш пароль)

**Пример `environment.properties` для PostgreSQL:**
```properties
db.platform=postgres
db.url=jdbc:postgresql://localhost:5432/itteamfinder
db.user=postgres
db.password=
```

**Доступные платформы** (параметр `db.platform`):
- `hsqldb` — HSQLDB файловый режим (по умолчанию)
- `mysql` — MySQL/JConnector
- `postgres` — PostgreSQL (добавлена в версии 1.0.0)

### Команды CLI

| Команда | Назначение |
|---|---|
| `help` | справка по командам |
| `system-info` | сведения о системе и проверка журналирования |
| `demo` | полный демонстрационный сценарий (подбор кандидатов и формирование команды) |
| `list-specialists`, `list-departments`, `list-vacancies`, `list-applications` | просмотр справочников |
| `create-department --name=... [--description=...]` | создание подразделения |
| `create-skill --name=... [--category=...]` | создание навыка |
| `create-employee --full-name=... --email=... --position=... --experience-years=... --department-id=...` | создание специалиста |
| `create-vacancy --title=... --description=... --recruiter-id=...` | создание вакансии |
| `view-specialist --employee-id=...` | карточка специалиста с навыками |
| `sort-specialists --field=fullName\|position\|experienceYears --ascending=true\|false` | сортировка специалистов |
| `filter-specialists [--position=...] [--min-experience=...] [--department-id=...]` | фильтрация специалистов |
| `search-specialists [--name-part=...] [--position=...] [--min-experience=...] [--skill-id=...] [--min-level=...]` | поиск специалистов |
| `select-candidates --vacancy-id=...` | подбор кандидатов с оценкой |
| `search-by-vacancy --vacancy-id=...` | поиск специалистов, полностью соответствующих требованиям вакансии |
| `form-team --project-id=... --employee-id=... --role=... [--start-date=YYYY-MM-DD] [--end-date=YYYY-MM-DD]` | назначение сотрудника на проект |
| `history [--class=...] [--status=SUCCESS\|FAULT]` | просмотр истории изменений |
| `config-list --key=... [--file=...]` | чтение `List<String>` из конфигурации |
| `config-map --key=... [--file=...]` | чтение `Map<Integer, String>` из конфигурации |
| `upload-file --file=...` | чтение файла (try/catch/finally) |
| `load-text-file --file=... [--expected-lines=...] [--substring=...]` | чтение файла с проверкой числа строк и подстроки |

## Конфигурация

Основные параметры (`environment.properties`):

| Ключ | Назначение | Значение по умолчанию |
|---|---|---|
| `storage.type` | хранилище данных: `csv`, `xml`, `jdbc`, `memory` | `csv` |
| `storage.csv.dir` | каталог CSV-файлов | `data/csv` |
| `storage.xml.dir` | каталог XML-файлов | `data/xml` |
| `db.platform` | платформа БД: `hsqldb` или `mysql` | `hsqldb` |
| `db.url`, `db.user`, `db.password` | параметры JDBC | HSQLDB в `./data/itteamfinder` |
| `history.type` | история: `mongo` (с резервом в памяти) или `memory` | `mongo` |
| `mongo.uri`, `mongo.database`, `mongo.collection` | параметры MongoDB | `mongodb://localhost:27017`, `itteamfinder`, `history` |
| `demo.planets` | демонстрационный `List<String>` (через запятую для `.properties`) | Земля,Сатурн,Марс,Венера |
| `demo.months.1` … `demo.months.12` | демонстрационный `Map<Integer, String>` | русские названия месяцев |

Для `history.type=mongo` при недоступной MongoDB приложение фиксирует предупреждение и автоматически переключается на хранение истории в памяти (`FallbackHistoryRepository`).

Для переключения на MySQL: `storage.type=jdbc`, `db.platform=mysql`, `db.url=jdbc:mysql://localhost:3306/itteamfinder`, `db.user=...`, `db.password=...`.

## Структура проекта

```
src/main/java/ru/sfedu/itteamfinder/
  ItTeamFinderClient.java        — фасад API и точка входа (main)
  Constants.java                 — константы конфигурации и ограничения
  api/ItTeamFinderService.java   — бизнес-логика и журналирование истории
  api/cli/CliRunner.java         — консольные команды (командный режим)
  api/cli/CliMenu.java           — интерактивное консольное меню
  api/dto/                       — CandidateMatch, EmployeeProfile, SkillLevelView, ApplicationDetails
  config/                        — AppConfig, ConfigReader, ридеры/утилиты properties/YAML/XML
  data/                          — IDataProvider, InMemoryDataProvider, фабрика и реестр провайдеров
  data/csv|xml|jdbc/             — реализации хранилищ CSV, XML (JAXB/DOM), JDBC (HSQLDB/MySQL)
  history/                       — HistoryService, HistoryConverter, репозитории MongoDB/память/fallback
  model/                         — сущности предметной области, перечисления, XML-адаптеры
  validation/Validator.java      — проверка входных данных
  exception/                     — иерархия исключений
src/main/resources/              — environment.properties/.yml/.xml, log4j2.properties, log4j2.xml
src/test/java/...                — 99 тестов JUnit 5 (TestBase и наборы тестов)
docs/diagrams/                   — диаграммы (PNG)
docs/source_plantuml/            — исходники диаграмм PlantUML
docs/report/                     — пояснительная записка (DOCX, PDF)
```

## Соответствие лабораторным работам

| № | Тема | Реализация | Тесты |
|---|---|---|---|
| 1 | Модель предметной области, UML | `model/*`, `docs/diagrams/01–06`, `docs/report` | `StorageIntegrationTest` |
| 2 | Log4j2 | `log4j2.properties` / `log4j2.xml`: Console + RollingFile (500 КБ, 2 архивные копии), уровни DEBUG/INFO/ERROR | `LoggingTest` |
| 3 | Конфигурация properties/YAML/XML | `config/*`, `environment.properties/.yml/.xml`, `List<String>` и `Map<Integer,String>` | `ConfigurationUtilsTest` |
| 4 | История в MongoDB | `history/*`, `HistoryContent` (7 полей), JSON/Map-преобразование | `HistoryConverterTest`, `MongoHistoryRepositoryTest` |
| 5 | CSV/XML CRUD | `DataProviderCsv`, `DataProviderXml`, интерфейс `IDataProvider` | `DataProviderCsvTest`, `DataProviderXmlTest` |
| 6 | Обработка ошибок | `exception/*`, `try/catch/finally` в `uploadFile`/`loadTextFile`, CLI-коды возврата | `FileAndHistoryClientTest`, `CliRunnerTest` |
| 7 | JDBC | `DataProviderJdbc`, переключение платформы `hsqldb`/`mysql` через `db.platform` | `DataProviderJdbcTest` |
| 8 | JUnit-тесты | `TestBase`, позитивные и негативные сценарии для всех методов API | 99 тестов |
| 9 | Бизнес-логика и интерактивное CLI | `ItTeamFinderService`, `CliMenu`, `CliRunner`, `ItTeamFinderClient` | `CliMenuTest` и все клиентские тесты |

## Принятые проектные решения

- Все сущности идентифицируются UUID; внешние ключи хранятся как плоские UUID-поля (`departmentId`, `vacancyId`, `employeeId`, `projectId`, `skillId`).
- Возвращающие сущность методы API обёрнуты в `Optional`; входные сигнатуры не содержат доменных сущностей (только примитивы, строки, UUID, даты, перечисления).
- Удаление сотрудника каскадно удаляет его навыки, отклики и назначения; удаление вакансии — требования и отклики; удаление проекта — назначения. Удаление подразделения с сотрудниками, навыка, используемого в связях, и рекрутера с вакансиями запрещено (`ValidationException`).
- Оценка кандидата: среднее по требованиям вакансии от `min(1, фактический уровень / требуемый уровень)`, умноженное на 100; кандидаты с оценкой 0 не включаются, сортировка по убыванию оценки.
- Статусы отклика: `NEW → IN_REVIEW → ACCEPTED/REJECTED`, `NEW → REJECTED`; `ACCEPTED` и `REJECTED` терминальны. Новые отклики и изменения требований/откликов допустимы только для открытой вакансии.
- Даты назначения должны лежать в границах проекта; уровень навыка — от 1 до 5; опыт и стаж — неотрицательные числа.
