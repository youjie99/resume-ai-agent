package com.resumeai.common.utils;

public final class JsonUtils {
    private JsonUtils() {
    }

    public static String extractJson(String content) {
        if (content == null || content.isBlank()) {
            return "{}";
        }
        String cleaned = content.trim()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("\\s*```$", "");
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        return start >= 0 && end > start ? cleaned.substring(start, end + 1) : cleaned;
    }
}
