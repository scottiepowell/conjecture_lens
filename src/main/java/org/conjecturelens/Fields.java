package org.conjecturelens;

import java.io.IOException;
import java.io.Reader;
import java.io.BufferedReader;
import java.util.LinkedHashMap;
import java.util.Map;

/** Deliberately small UTF-8 key=value format: no interpolation, escapes or continuations. */
final class Fields {
    static Map<String, String> read(Reader reader, Failure.Code code) throws IOException {
        var fields = new LinkedHashMap<String, String>();
        try (var lines = new BufferedReader(reader)) {
            String line;
            int size = 0;
            while ((line = lines.readLine()) != null) {
                size += line.length();
                if (size > 65536) throw new Failure(code);
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int equals = line.indexOf('=');
                if (equals < 1) throw new Failure(code);
                String key = line.substring(0, equals).strip();
                String value = line.substring(equals + 1).strip();
                if (fields.putIfAbsent(key, value) != null || value.isEmpty()) throw new Failure(code);
            }
        }
        return fields;
    }
}
