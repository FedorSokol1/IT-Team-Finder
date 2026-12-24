package ru.sfedu.itteamfinder.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import ru.sfedu.itteamfinder.exception.ConfigurationException;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Чтение переменных окружения из YAML-файла.
 * Вложенные объекты и массивы преобразуются в плоские ключи:
 * {@code demo.months.1=Январь}, {@code demo.planets[0]=Земля}.
 */
public class YamlConfigReader implements ConfigReader {

    private final ObjectMapper mapper = new ObjectMapper(new YAMLFactory());

    @Override
    public Map<String, String> read(Path path) {
        Map<String, String> result = new LinkedHashMap<>();
        try {
            JsonNode root = mapper.readTree(path.toFile());
            if (root == null || root.isNull() || root.isMissingNode()) {
                return result;
            }
            if (!root.isObject()) {
                throw new ConfigurationException("Корневой элемент YAML-конфигурации должен быть объектом");
            }
            flatten(root, "", result);
            return result;
        } catch (IOException ex) {
            throw new ConfigurationException("Не удалось прочитать YAML-конфигурацию: " + path, ex);
        }
    }

    private void flatten(JsonNode node, String prefix, Map<String, String> target) {
        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String key = prefix.isEmpty() ? field.getKey() : prefix + "." + field.getKey();
                flatten(field.getValue(), key, target);
            }
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                flatten(node.get(i), prefix + "[" + i + "]", target);
            }
        } else if (!node.isNull()) {
            target.put(prefix, node.asText());
        }
    }
}
