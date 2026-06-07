package com.example.demo1.model;

import com.google.gson.*;

import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LocalDateTimeAdapter implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
    private static final DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    @Override
    public JsonElement serialize(LocalDateTime src, Type source, JsonSerializationContext context) {
        return new JsonPrimitive(src.format(formatter));
    }
    @Override
    public LocalDateTime deserialize(JsonElement json, Type source2, JsonDeserializationContext context) throws JsonParseException {
        return LocalDateTime.parse(json.getAsString(), formatter);
    }
}
