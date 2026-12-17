package ecowarrior.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * File: AssetJson.java — Kelas AssetJson.
 * Peran: Pembaca konfigurasi JSON untuk paket pendukung map.
 *
 * Pembaca JSON sederhana untuk manifest dan layout aset, tanpa dependensi eksternal.
 * Objek dan array bersarang dibaca secara rekursif sesuai tipe nilai yang ditemukan.
 */
final class AssetJson {
    private final String source;
    // Posisi pembacaan yang juga menunjukkan letak kesalahan format.
    private int cursor;

    private AssetJson(String source) {
        this.source = source;
    }

    /** Membaca satu objek JSON dari path yang diberikan dan menolak data tambahan setelah objek akar. */
    static Map<String, Object> read(Path path) throws IOException {
        AssetJson reader = new AssetJson(Files.readString(path));
        Object value = reader.value();
        reader.skipWhitespace();
        if (reader.cursor != reader.source.length() || !(value instanceof Map<?, ?>)) {
            throw reader.invalid();
        }
        return object(value);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(Object value) {
        return (Map<String, Object>) value;
    }

    static List<?> array(Object value) {
        return (List<?>) value;
    }

    private Object value() throws IOException {
        skipWhitespace();
        if (cursor == source.length()) {
            throw invalid();
        }
        return switch (source.charAt(cursor)) {
            case '{' -> readObject();
            case '[' -> readArray();
            case '"' -> readString();
            case 't' -> literal("true", true);
            case 'f' -> literal("false", false);
            case 'n' -> literal("null", null);
            default -> readNumber();
        };
    }

    private Map<String, Object> readObject() throws IOException {
        require('{');
        Map<String, Object> object = new LinkedHashMap<>();
        if (!take('}')) {
            do {
                String key = readString();
                require(':');
                object.put(key, value());
            } while (take(','));
            require('}');
        }
        return object;
    }

    private List<Object> readArray() throws IOException {
        require('[');
        List<Object> array = new ArrayList<>();
        if (!take(']')) {
            do {
                array.add(value());
            } while (take(','));
            require(']');
        }
        return array;
    }

    private String readString() throws IOException {
        require('"');
        StringBuilder result = new StringBuilder();
        while (cursor < source.length()) {
            char character = source.charAt(cursor++);
            if (character == '"') {
                return result.toString();
            }
            if (character == '\\') {
                character = readEscape();
            } else if (character < ' ') {
                throw invalid();
            }
            result.append(character);
        }
        throw invalid();
    }

    private char readEscape() throws IOException {
        if (cursor == source.length()) {
            throw invalid();
        }
        return switch (source.charAt(cursor++)) {
            case '"', '\\', '/' -> source.charAt(cursor - 1);
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> readUnicode();
            default -> throw invalid();
        };
    }

    private char readUnicode() throws IOException {
        if (cursor + 4 > source.length()) {
            throw invalid();
        }
        try {
            char character = (char) Integer.parseInt(source.substring(cursor, cursor + 4), 16);
            cursor += 4;
            return character;
        } catch (NumberFormatException e) {
            throw invalid();
        }
    }

    private Number readNumber() throws IOException {
        int start = cursor;
        while (cursor < source.length() && "-+0123456789.eE".indexOf(source.charAt(cursor)) >= 0) {
            cursor++;
        }
        try {
            return Double.valueOf(source.substring(start, cursor));
        } catch (NumberFormatException e) {
            throw invalid();
        }
    }

    private Object literal(String token, Object result) throws IOException {
        if (!source.startsWith(token, cursor)) {
            throw invalid();
        }
        cursor += token.length();
        return result;
    }

    // Lewati spasi; posisi hanya maju melewati karakter yang dicari jika cocok.
    private boolean take(char character) {
        skipWhitespace();
        if (cursor < source.length() && source.charAt(cursor) == character) {
            cursor++;
            return true;
        }
        return false;
    }

    private void require(char character) throws IOException {
        if (!take(character)) {
            throw invalid();
        }
    }

    private void skipWhitespace() {
        while (cursor < source.length() && Character.isWhitespace(source.charAt(cursor))) {
            cursor++;
        }
    }

    private IOException invalid() {
        return new IOException("JSON aset tidak valid pada offset " + cursor);
    }
}
