package com.example.pf2sheet.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;

/**
 * Wrapper singleton de Jackson.
 * Configurado para ignorar campos desconocidos —
 * los JSONs de FoundryVTT tienen muchos campos de automatización
 * que no nos interesan.
 */
public class JsonMapper {

    private static JsonMapper instance;
    private final ObjectMapper mapper;

    private JsonMapper() {
        this.mapper = new ObjectMapper();
        // Ignorar campos del JSON que no tenemos en nuestros modelos
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static JsonMapper getInstance() {
        if (instance == null) {
            instance = new JsonMapper();
        }
        return instance;
    }

    /** Deserializa un InputStream a una clase Java */
    public <T> T readValue(InputStream is, Class<T> clazz) throws IOException {
        return mapper.readValue(is, clazz);
    }

    /**
     * Lee un JSON como árbol genérico.
     * Útil para extraer solo los campos que necesitamos
     * sin crear un modelo completo.
     */
    public JsonNode readTree(InputStream is) throws IOException {
        return mapper.readTree(is);
    }

    public JsonNode readTree(String json) throws IOException {
        return mapper.readTree(json);
    }

    /**
     * Extrae de forma segura un texto de un nodo JSON.
     * Devuelve "" si el nodo o campo no existe.
     */
    public static String getText(JsonNode node, String... path) {
        JsonNode current = node;
        for (String key : path) {
            if (current == null || !current.has(key)) return "";
            current = current.get(key);
        }
        return current != null && !current.isNull() ? current.asText("") : "";
    }

    /**
     * Extrae de forma segura un entero de un nodo JSON.
     * Devuelve defaultVal si el nodo o campo no existe.
     */
    public static int getInt(JsonNode node, int defaultVal, String... path) {
        JsonNode current = node;
        for (String key : path) {
            if (current == null || !current.has(key)) return defaultVal;
            current = current.get(key);
        }
        return current != null && !current.isNull() ? current.asInt(defaultVal) : defaultVal;
    }
}