package ru.sfedu.itteamfinder.model.adapter;

import javax.xml.bind.annotation.adapters.XmlAdapter;
import java.util.UUID;

/**
 * Преобразует UUID в строку и обратно для JAXB.
 */
public class UuidXmlAdapter extends XmlAdapter<String, UUID> {

    @Override
    public UUID unmarshal(String value) {
        return value == null || value.trim().isEmpty() ? null : UUID.fromString(value.trim());
    }

    @Override
    public String marshal(UUID value) {
        return value == null ? null : value.toString();
    }
}
