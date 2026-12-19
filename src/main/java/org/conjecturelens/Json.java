package org.conjecturelens;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Output-only JSON encoding for our fixed data structures; no JSON ingestion. */
final class Json {
    static String encode(Object value) {
        if (value == null) return "null";
        if (value instanceof String s) return quote(s);
        if (value instanceof Boolean || value instanceof Integer) return value.toString();
        if (value instanceof BigDecimal d) return d.toPlainString();
        if (value instanceof List<?> list)
            return list.stream().map(Json::encode).collect(Collectors.joining(",", "[", "]"));
        if (value instanceof Map<?, ?> map)
            return map.entrySet().stream().map(e -> quote((String)e.getKey()) + ":" + encode(e.getValue()))
                .collect(Collectors.joining(",", "{", "}"));
        throw new IllegalArgumentException("Unsupported JSON type");
    }
    static String quote(String s) {
        var out = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                default -> {
                    if (c < 0x20 || Character.isSurrogate(c)) out.append(String.format("\\u%04x", (int)c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }
}
