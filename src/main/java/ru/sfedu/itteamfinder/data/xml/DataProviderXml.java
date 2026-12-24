package ru.sfedu.itteamfinder.data.xml;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import ru.sfedu.itteamfinder.data.IDataProvider;
import ru.sfedu.itteamfinder.exception.DataAccessException;
import ru.sfedu.itteamfinder.model.Identifiable;

import javax.xml.XMLConstants;
import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Обобщённая реализация CRUD для XML-файлов (JAXB).
 * Каждая сущность хранится в отдельном файле {@code <Entity>.xml} в контейнере {@code <records>}.
 *
 * @param <T> тип сущности
 */
public class DataProviderXml<T extends Identifiable> implements IDataProvider<T> {

    private static final Logger LOG = LogManager.getLogger(DataProviderXml.class);
    private static final String ROOT_ELEMENT = "records";

    private final Class<T> entityClass;
    private final Path directory;
    private final Path file;
    private JAXBContext context;
    private boolean initialized;

    public DataProviderXml(Class<T> entityClass, Path directory) {
        this.entityClass = entityClass;
        this.directory = directory;
        this.file = directory.resolve(entityClass.getSimpleName() + ".xml");
    }

    private JAXBContext context() {
        if (context == null) {
            try {
                context = JAXBContext.newInstance(entityClass);
            } catch (JAXBException ex) {
                throw new DataAccessException("Не удалось создать JAXB-контекст для " + entityClass.getName(), ex);
            }
        }
        return context;
    }

    @Override
    public synchronized void initDataSource() {
        try {
            Files.createDirectories(directory);
            if (!Files.exists(file) || Files.size(file) == 0L) {
                writeRecords(new ArrayList<>());
            }
            initialized = true;
            LOG.debug("DataProviderXml[{}]: источник инициализирован: {}",
                    entityClass.getSimpleName(), file.toAbsolutePath());
        } catch (IOException ex) {
            LOG.error("DataProviderXml[{}]: ошибка инициализации файла {}",
                    entityClass.getSimpleName(), file, ex);
            throw new DataAccessException("Не удалось инициализировать XML-файл: " + file, ex);
        }
    }

    private void ensureInitialized() {
        if (!initialized) {
            initDataSource();
        }
    }

    @Override
    public synchronized T saveRecord(T record) {
        ensureInitialized();
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя сохранить запись без идентификатора");
        }
        List<T> records = readRecords();
        boolean exists = records.stream().anyMatch(item -> record.getId().equals(item.getId()));
        if (exists) {
            throw new DataAccessException("Запись с id=" + record.getId() + " уже существует в " + file);
        }
        records.add(record);
        writeRecords(records);
        LOG.debug("DataProviderXml[{}]: сохранена запись id={}", entityClass.getSimpleName(), record.getId());
        return record;
    }

    @Override
    public synchronized Optional<T> getRecordById(UUID id) {
        ensureInitialized();
        return readRecords().stream().filter(item -> item.getId().equals(id)).findFirst();
    }

    @Override
    public synchronized List<T> getAllRecords() {
        ensureInitialized();
        return readRecords();
    }

    @Override
    public synchronized T updateRecord(T record) {
        ensureInitialized();
        if (record == null || record.getId() == null) {
            throw new DataAccessException("Нельзя обновить запись без идентификатора");
        }
        List<T> records = readRecords();
        boolean replaced = false;
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).getId().equals(record.getId())) {
                records.set(i, record);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            throw new DataAccessException("Запись с id=" + record.getId() + " не найдена в " + file);
        }
        writeRecords(records);
        LOG.debug("DataProviderXml[{}]: обновлена запись id={}", entityClass.getSimpleName(), record.getId());
        return record;
    }

    @Override
    public synchronized boolean deleteRecord(UUID id) {
        ensureInitialized();
        List<T> records = readRecords();
        boolean removed = records.removeIf(item -> item.getId().equals(id));
        if (removed) {
            writeRecords(records);
        }
        LOG.debug("DataProviderXml[{}]: удаление id={}, результат={}", entityClass.getSimpleName(), id, removed);
        return removed;
    }

    private List<T> readRecords() {
        List<T> result = new ArrayList<>();
        try {
            DocumentBuilder builder = newDocumentBuilder();
            Document document = builder.parse(file.toFile());
            Element root = document.getDocumentElement();
            if (root == null || !ROOT_ELEMENT.equals(root.getTagName())) {
                throw new DataAccessException("Корневой элемент XML-файла " + file
                        + " должен иметь имя <" + ROOT_ELEMENT + ">");
            }
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                T entity = context().createUnmarshaller().unmarshal(node, entityClass).getValue();
                result.add(entity);
            }
            return result;
        } catch (DataAccessException ex) {
            throw ex;
        } catch (Exception ex) {
            LOG.error("DataProviderXml[{}]: ошибка чтения файла {}", entityClass.getSimpleName(), file, ex);
            throw new DataAccessException("Не удалось прочитать XML-файл: " + file, ex);
        }
    }

    private void writeRecords(List<T> records) {
        try {
            Document document = newDocumentBuilder().newDocument();
            Element root = document.createElement(ROOT_ELEMENT);
            document.appendChild(root);
            for (T record : records) {
                Element element = marshalToElement(record);
                Node imported = document.importNode(element, true);
                root.appendChild(imported);
            }
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            try (OutputStream output = Files.newOutputStream(file)) {
                Source source = new DOMSource(document);
                Result target = new StreamResult(output);
                transformer.transform(source, target);
            }
        } catch (DataAccessException ex) {
            throw ex;
        } catch (Exception ex) {
            LOG.error("DataProviderXml[{}]: ошибка записи файла {}", entityClass.getSimpleName(), file, ex);
            throw new DataAccessException("Не удалось записать XML-файл: " + file, ex);
        }
    }

    private Element marshalToElement(T record) throws JAXBException, Exception {
        Marshaller marshaller = context().createMarshaller();
        marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.FALSE);
        StringWriter writer = new StringWriter();
        marshaller.marshal(record, writer);
        Document fragment = newDocumentBuilder().parse(new InputSource(new StringReader(writer.toString())));
        return fragment.getDocumentElement();
    }

    private DocumentBuilder newDocumentBuilder() {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            return factory.newDocumentBuilder();
        } catch (Exception ex) {
            throw new DataAccessException("Не удалось создать XML-парсер", ex);
        }
    }

    public Path getFile() {
        return file;
    }
}
