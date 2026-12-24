package ru.sfedu.itteamfinder;

/**
 * Константы приложения: имена свойств конфигурации, значения по умолчанию
 * и имена системных свойств JVM.
 */
public final class Constants {

    private Constants() {
    }

    /** Системное свойство JVM с путём к файлу переменных окружения. */
    public static final String CONFIG_PATH_PROPERTY = "config.path";

    /** Путь к конфигурации по умолчанию. */
    public static final String DEFAULT_CONFIG_PATH = "environment.properties";

    /** Альтернативное имя файла конфигурации (требование практикума). */
    public static final String LEGACY_CONFIG_PATH = "environment.property";

    /** Тип активного хранилища: csv, xml, jdbc, memory. */
    public static final String STORAGE_TYPE = "storage.type";

    /** Каталог CSV-файлов. */
    public static final String STORAGE_CSV_DIR = "storage.csv.dir";

    /** Каталог XML-файлов. */
    public static final String STORAGE_XML_DIR = "storage.xml.dir";

    /** Платформа БД: hsqldb или mysql. */
    public static final String DB_PLATFORM = "db.platform";

    /** JDBC URL базы данных. */
    public static final String DB_URL = "db.url";

    /** Пользователь БД. */
    public static final String DB_USER = "db.user";

    /** Пароль БД. */
    public static final String DB_PASSWORD = "db.password";

    /** Класс JDBC-драйвера (необязательное переопределение). */
    public static final String DB_DRIVER = "db.driver";

    /** URI подключения к MongoDB. */
    public static final String MONGO_URI = "mongo.uri";

    /** Имя базы данных MongoDB. */
    public static final String MONGO_DATABASE = "mongo.database";

    /** Имя коллекции истории изменений. */
    public static final String MONGO_COLLECTION = "mongo.collection";

    /** Тип хранилища истории: mongo или memory. */
    public static final String HISTORY_TYPE = "history.type";

    /** Имя пользователя (actor) по умолчанию для истории изменений. */
    public static final String DEFAULT_ACTOR = "system";

    /** Значения по умолчанию для каталогов и хранилищ. */
    public static final String DEFAULT_STORAGE_TYPE = "csv";
    public static final String DEFAULT_CSV_DIR = "data/csv";
    public static final String DEFAULT_XML_DIR = "data/xml";
    public static final String DEFAULT_DB_PLATFORM = "hsqldb";
    public static final String DEFAULT_DB_USER = "SA";
    public static final String DEFAULT_DB_PASSWORD = "";
    public static final String DEFAULT_MONGO_URI = "mongodb://localhost:27017";
    public static final String DEFAULT_MONGO_DATABASE = "itteamfinder";
    public static final String DEFAULT_MONGO_COLLECTION = "history";
    public static final String DEFAULT_HISTORY_TYPE = "mongo";

    /** Демонстрационные ключи для лабораторной работы по конфигурации. */
    public static final String DEMO_PLANETS = "demo.planets";
    public static final String DEMO_MONTHS = "demo.months";

    /** Ограничения предметной области. */
    public static final int MIN_SKILL_LEVEL = 1;
    public static final int MAX_SKILL_LEVEL = 5;

    /** Расширения поддерживаемых форматов конфигурации. */
    public static final String EXT_PROPERTIES = ".properties";
    public static final String EXT_PROPERTY = ".property";
    public static final String EXT_YML = ".yml";
    public static final String EXT_YAML = ".yaml";
    public static final String EXT_XML = ".xml";
}
