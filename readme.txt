IT Team Finder — лабораторные работы по дисциплине «Архитектура информационных систем»
=====================================================================================

Автор: Соколовский Ф. А.
Стек: Java 11+, Maven, Log4j2, OpenCSV, JAXB, HSQLDB/MySQL, MongoDB Java Driver, Jackson, JUnit 5.

Состав поставки
---------------
- target/itteamfinder.jar      — исполняемый fat JAR (библиотека + CLI)
- environment.properties       — конфигурация (properties)
- environment.property         — альтернативное имя конфигурации (properties)
- environment.yml / environment.xml — примеры конфигурации YAML и XML (в каталоге ресурсов/архива)
- log4j2.properties            — основная конфигурация журналирования Log4j2 (properties)
- log4j2.xml                   — эквивалентная XML-конфигурация журналирования Log4j2
- readme.txt                   — данный файл
- docs/report/                 — пояснительная записка (DOCX, PDF)
- docs/diagrams/               — диаграммы UML (PNG)
- docs/source_plantuml/        — исходные файлы диаграмм PlantUML
- src/                         — исходный код и тесты
- pom.xml                      — конфигурация Maven

Быстрый запуск
--------------
  java -jar itteamfinder.jar help
  java -jar itteamfinder.jar demo
  java -jar itteamfinder.jar system-info
  java -jar itteamfinder.jar config-list --key=demo.planets
  java -jar itteamfinder.jar config-map --key=demo.months
  java -jar itteamfinder.jar history --status=SUCCESS

Путь к файлу конфигурации задаётся системным свойством:
  java -Dconfig.path=environment.properties -jar itteamfinder.jar list-specialists
  java -Dconfig.path=environment.yml -jar itteamfinder.jar config-list --key=demo.planets
  java -Dconfig.path=environment.xml -jar itteamfinder.jar config-map --key=demo.months

Если свойство -Dconfig.path не задано, приложение ищет environment.properties,
затем environment.property в рабочем каталоге, затем ресурс classpath.

Сборка и тесты
--------------
  mvn clean test       — запуск 97 тестов JUnit 5
  mvn clean package    — сборка target/itteamfinder.jar

Переключение хранилищ (environment.properties)
----------------------------------------------
- storage.type=csv | xml | jdbc | memory
- db.platform=hsqldb | mysql (при storage.type=jdbc)
- history.type=mongo | memory (при недоступности MongoDB история
  автоматически сохраняется в памяти процесса)

Журналирование
--------------
Консоль (INFO) и прокручиваемый файл logs/itteamfinder.log (до 500 КБ, до 2 архивных
копий, уровень DEBUG для пакета ru.sfedu.itteamfinder). Конфигурация задаётся файлом
log4j2.properties (основной, загружается из classpath) или log4j2.xml. Вызовы System.out
в коде приложения не используются.

Пример запуска с явным указанием конфигурации и логгера:
  java -Dconfig.path=environment.property -Dlog4j.configurationFile=log4j2.properties \
       -jar itteamfinder.jar system-info

Команда demo выполняется в хранилище в памяти и не требует MongoDB и очистки data/.

Демонстрационные коллекции конфигурации
---------------------------------------
- List<String> demo.planets: Земля, Сатурн, Марс, Венера
- Map<Integer, String> demo.months: 1..12 — названия месяцев на русском языке

Подробные инструкции и описание лабораторных работ — в docs/report и README.md.
