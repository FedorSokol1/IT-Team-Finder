IT Team Finder — laboratory works on "Information Systems Architecture"
=====================================================================================

Author: Sokolovskiy F. A.
Stack: Java 8+ (built with --release 8), Maven, Log4j2, OpenCSV, JAXB, HSQLDB/MySQL,
MongoDB Java Driver, Jackson, JUnit 5.

Package contents
----------------
- target/itteamfinder.jar      — executable fat JAR (library + CLI)
- environment.properties       — configuration (properties)
- environment.property         — alternative configuration name (properties)
- environment.yml / environment.xml — YAML and XML configuration examples (resources/archive)
- log4j2.properties            — main Log4j2 logging configuration (properties)
- log4j2.xml                   — equivalent Log4j2 logging configuration (XML)
- readme.txt                   — this file
- docs/report/                 — explanatory report (DOCX, PDF)
- docs/diagrams/               — UML diagrams (PNG)
- docs/source_plantuml/        — PlantUML diagram sources
- src/                         — source code and tests
- pom.xml                      — Maven configuration

Quick start
-----------
  java -jar itteamfinder.jar help
  java -jar itteamfinder.jar demo
  java -jar itteamfinder.jar system-info
  java -jar itteamfinder.jar config-list --key=demo.planets
  java -jar itteamfinder.jar config-map --key=demo.months
  java -jar itteamfinder.jar history --status=SUCCESS

Configuration file path is set by a system property:
  java -Dconfig.path=environment.properties -jar itteamfinder.jar list-specialists
  java -Dconfig.path=environment.yml -jar itteamfinder.jar config-list --key=demo.planets
  java -Dconfig.path=environment.xml -jar itteamfinder.jar config-map --key=demo.months

If -Dconfig.path is not set, the application looks for environment.properties,
then environment.property in the working directory, then the classpath resource.

Build and tests
---------------
  mvn clean test       — run 99 JUnit 5 tests
  mvn clean package    — build target/itteamfinder.jar

Switching storages (environment.properties)
-------------------------------------------
- storage.type=csv | xml | jdbc | memory
- db.platform=hsqldb | mysql (when storage.type=jdbc)
- history.type=mongo | memory (if MongoDB is unavailable, history is
  automatically saved in process memory)

Logging
-------
Console (INFO) and rolling file logs/itteamfinder.log (up to 500 KB, up to 2 archive
copies, DEBUG level for package ru.sfedu.itteamfinder). Configuration is set by
log4j2.properties (main, loaded from classpath) or log4j2.xml. System.out is not
used in application code.

Example run with explicit configuration and logger:
  java -Dconfig.path=environment.property -Dlog4j.configurationFile=log4j2.properties \
       -jar itteamfinder.jar system-info

The demo command runs in memory storage and does not require MongoDB or cleanup of data/.

Demo configuration collections
------------------------------
- List<String> demo.planets: Earth, Saturn, Mars, Venus
- Map<Integer, String> demo.months: 1..12 — English month names

Detailed instructions and laboratory descriptions are in docs/report and README.md.
