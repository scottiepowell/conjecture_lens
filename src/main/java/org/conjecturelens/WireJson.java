package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;

/** Strict, bounded JSON using Gson's streaming parser; duplicate fields are rejected. */
final class WireJson {
    static JsonObject parse(String text) {
        try (var reader = new JsonReader(new StringReader(text))) {
            if (text.length() > 2_000_000) bad();
            reader.setStrictness(Strictness.STRICT);
            JsonElement value = read(reader, 0);
            if (reader.peek() != JsonToken.END_DOCUMENT || !value.isJsonObject()) bad();
            return value.getAsJsonObject();
        } catch (IOException | RuntimeException e) { throw new Failure(Failure.Code.PROVIDER_RESPONSE); }
    }
    private static JsonElement read(JsonReader r, int depth) throws IOException {
        if (depth > 32) bad();
        switch (r.peek()) {
            case BEGIN_OBJECT -> {
                var result = new JsonObject(); r.beginObject();
                while (r.hasNext()) {
                    String name = r.nextName();
                    if (result.has(name)) bad();
                    result.add(name, read(r, depth + 1));
                }
                r.endObject(); return result;
            }
            case BEGIN_ARRAY -> {
                var result = new JsonArray(); r.beginArray();
                while (r.hasNext()) result.add(read(r, depth + 1));
                r.endArray(); return result;
            }
            case STRING -> { return new JsonPrimitive(r.nextString()); }
            case NUMBER -> {
                String n = r.nextString();
                if (n.length() > 80) bad();
                BigDecimal decimal = new BigDecimal(n);
                if (Math.abs((long) decimal.scale()) > 100) bad();
                return new JsonPrimitive(decimal);
            }
            case BOOLEAN -> { return new JsonPrimitive(r.nextBoolean()); }
            case NULL -> { r.nextNull(); return JsonNull.INSTANCE; }
            default -> { bad(); return null; }
        }
    }
    static JsonObject obj(JsonObject o, String key) {
        JsonElement value = o.get(key);
        if (value == null || !value.isJsonObject()) bad();
        return value.getAsJsonObject();
    }
    static String str(JsonObject o, String key) {
        JsonElement value = o.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) bad();
        return value.getAsString();
    }
    static BigDecimal number(JsonObject o, String key) {
        JsonElement value = o.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) bad();
        return value.getAsBigDecimal();
    }
    static int count(JsonObject o, String key) {
        try { int value = number(o, key).intValueExact(); if (value < 0) bad(); return value; }
        catch (ArithmeticException e) { throw new Failure(Failure.Code.PROVIDER_RESPONSE); }
    }
    static void bad() { throw new Failure(Failure.Code.PROVIDER_RESPONSE); }
}
