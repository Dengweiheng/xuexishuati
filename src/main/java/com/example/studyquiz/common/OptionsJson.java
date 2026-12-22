package com.example.studyquiz.common;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 选项 JSON 的序列化与反序列化，固定按 A/B/C/D 顺序返回。
 */
public final class OptionsJson {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<LinkedHashMap<String, String>> TYPE = new TypeReference<>() {
    };

    private OptionsJson() {
    }

    public static String toJson(Map<String, String> options) {
        try {
            return MAPPER.writeValueAsString(options);
        } catch (Exception e) {
            throw new IllegalStateException("选项序列化失败", e);
        }
    }

    public static Map<String, String> parse(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return MAPPER.readValue(json, TYPE);
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }
}
