package ru.sfedu.itteamfinder.config;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import ru.sfedu.itteamfinder.exception.ConfigurationException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Чтение переменных окружения из XML-файла.
 * Поддерживается структура:
 * <pre>
 * &lt;config&gt;
 *   &lt;property name="key" value="value"/&gt;
 *   &lt;list name="key"&gt;&lt;item&gt;...&lt;/item&gt;&lt;/list&gt;
 *   &lt;map name="key"&gt;&lt;entry key="1" value="..."/&gt;&lt;/map&gt;
 * &lt;/config&gt;
 * </pre>
 */
public class XmlConfigReader implements ConfigReader {

    @Override
    public Map<String, String> read(Path path) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document document = factory.newDocumentBuilder().parse(path.toFile());
            Element root = document.getDocumentElement();
            Map<String, String> result = new LinkedHashMap<>();
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (!(node instanceof Element)) {
                    continue;
                }
                Element element = (Element) node;
                String tag = element.getTagName();
                if ("property".equals(tag)) {
                    String name = requiredAttribute(element, "name");
                    String value = element.hasAttribute("value")
                            ? element.getAttribute("value") : element.getTextContent().trim();
                    result.put(name, value);
                } else if ("list".equals(tag)) {
                    String name = requiredAttribute(element, "name");
                    NodeList items = element.getElementsByTagName("item");
                    for (int j = 0; j < items.getLength(); j++) {
                        result.put(name + "[" + j + "]", items.item(j).getTextContent().trim());
                    }
                } else if ("map".equals(tag)) {
                    String name = requiredAttribute(element, "name");
                    NodeList entries = element.getElementsByTagName("entry");
                    for (int j = 0; j < entries.getLength(); j++) {
                        Element entry = (Element) entries.item(j);
                        String key = requiredAttribute(entry, "key");
                        String value = entry.hasAttribute("value")
                                ? entry.getAttribute("value") : entry.getTextContent().trim();
                        result.put(name + "." + key, value);
                    }
                } else {
                    throw new ConfigurationException("Неизвестный элемент XML-конфигурации: " + tag);
                }
            }
            return result;
        } catch (ConfigurationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ConfigurationException("Не удалось прочитать XML-конфигурацию: " + path, ex);
        }
    }

    private String requiredAttribute(Element element, String attribute) {
        if (!element.hasAttribute(attribute) || element.getAttribute(attribute).trim().isEmpty()) {
            throw new ConfigurationException("В элементе <" + element.getTagName()
                    + "> отсутствует обязательный атрибут '" + attribute + "'");
        }
        return element.getAttribute(attribute).trim();
    }
}
