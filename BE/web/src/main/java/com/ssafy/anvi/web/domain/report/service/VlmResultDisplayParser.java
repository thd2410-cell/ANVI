package com.ssafy.anvi.web.domain.report.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Set;

final class VlmResultDisplayParser {

    record DisplayContent(
            String title,
            String description
    ) {
    }

    private static final String DEFAULT_TITLE = "감지 이벤트";
    private static final String DEFAULT_DESCRIPTION = "상세 설명이 없습니다.";
    private static final int MAX_DEPTH = 8;

    private static final Set<String> TITLE_KEYS = Set.of(
            "title", "name", "label", "scenario", "vlmscenario", "제목"
    );
    private static final Set<String> DESCRIPTION_KEYS = Set.of(
            "description", "desc", "content", "message", "reason", "detail", "details",
            "summary", "explanation", "설명", "내용", "사유", "근거"
    );

    private final ObjectMapper objectMapper = new ObjectMapper();

    DisplayContent parse(String vlmResult) {
        String raw = vlmResult == null ? "" : vlmResult.trim();
        if (raw.isBlank()) {
            return new DisplayContent(DEFAULT_TITLE, DEFAULT_DESCRIPTION);
        }

        String jsonCandidate = stripJsonFence(raw);
        if (looksLikeJson(jsonCandidate)) {
            try {
                JsonNode root = objectMapper.readTree(jsonCandidate);
                if (root.isTextual()) {
                    return parse(root.asText());
                }
                String title = normalizeWhitespace(findStringByKeys(root, TITLE_KEYS, 0));
                String description = normalizeWhitespace(findStringByKeys(root, DESCRIPTION_KEYS, 0));
                return new DisplayContent(
                        title.isBlank() ? DEFAULT_TITLE : title,
                        description.isBlank() ? DEFAULT_DESCRIPTION : description
                );
            } catch (Exception ignored) {
                // fall through to plain-text handling. Old data may contain non-JSON VLM output.
            }
        }

        String plainText = normalizeWhitespace(raw);
        return new DisplayContent(
                DEFAULT_TITLE,
                plainText.isBlank() ? DEFAULT_DESCRIPTION : plainText
        );
    }

    private String findStringByKeys(JsonNode node, Set<String> keys, int depth) {
        if (node == null || node.isNull() || depth > MAX_DEPTH) {
            return "";
        }

        if (node.isObject()) {
            for (var entry : node.properties()) {
                String key = entry.getKey().trim().toLowerCase(Locale.ROOT);
                if (keys.contains(key)) {
                    String value = displayString(entry.getValue());
                    if (!value.isBlank()) {
                        return value;
                    }
                }
            }

            for (var entry : node.properties()) {
                String found = findStringByKeys(entry.getValue(), keys, depth + 1);
                if (!found.isBlank()) {
                    return found;
                }
            }
            return "";
        }

        if (node.isArray()) {
            for (JsonNode child : node) {
                String found = findStringByKeys(child, keys, depth + 1);
                if (!found.isBlank()) {
                    return found;
                }
            }
        }

        return "";
    }

    private String displayString(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        if (node.isTextual() || node.isNumber() || node.isBoolean()) {
            return node.asText();
        }
        return "";
    }

    private String stripJsonFence(String value) {
        return value
                .replaceFirst("(?is)^```(?:json)?\\s*", "")
                .replaceFirst("(?is)\\s*```$", "")
                .trim();
    }

    private boolean looksLikeJson(String value) {
        return (value.startsWith("{") && value.endsWith("}"))
                || (value.startsWith("[") && value.endsWith("]"));
    }

    private String normalizeWhitespace(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ");
    }
}
