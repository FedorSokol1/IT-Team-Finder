package ru.sfedu.itteamfinder.model.adapter;

import javax.xml.bind.annotation.adapters.XmlAdapter;
import java.time.LocalDateTime;

/**
 * Преобразует LocalDateTime в ISO-строку и обратно для JAXB.
 */
public class LocalDateTimeXmlAdapter extends XmlAdapter<String, LocalDateTime> {

    @Override
    public LocalDateTime unmarshal(String value) {
        return value == null || value.trim().isEmpty() ? null : LocalDateTime.parse(value.trim());
    }

    @Override
    public String marshal(LocalDateTime value) {
        return value == null ? null : value.toString();
    }
}
