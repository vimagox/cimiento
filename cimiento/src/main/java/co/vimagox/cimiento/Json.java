package co.vimagox.cimiento;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Just enough JSON: objects keep their order, values are strings, booleans, numbers, lists and objects. Read numbers
 * are a Long when whole, else a Double.
 */
final class Json {

    private Json() {
    }

    /** An object, from key and value pairs: {@code object("ok", true, "path", "a")}. */
    static Map<String, Object> object(Object... pairs) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], pairs[i + 1]);
        return m;
    }

    static String write(Object value) {
        StringBuilder out = new StringBuilder();
        write(value, out);
        return out.toString();
    }

    private static void write(Object value, StringBuilder out) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof Boolean || value instanceof Number) {
            out.append(value);
        } else if (value instanceof Map) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) value).entrySet()) {
                if (!first) out.append(',');
                first = false;
                string(String.valueOf(e.getKey()), out);
                out.append(':');
                write(e.getValue(), out);
            }
            out.append('}');
        } else if (value instanceof Iterable) {
            out.append('[');
            boolean first = true;
            for (Object item : (Iterable<?>) value) {
                if (!first) out.append(',');
                first = false;
                write(item, out);
            }
            out.append(']');
        } else {
            string(String.valueOf(value), out);
        }
    }

    private static void string(String s, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        out.append('"');
    }

    /** Reads one JSON value; throws IllegalArgumentException when the text is not JSON. */
    static Object parse(String text) {
        Reader r = new Reader(text);
        Object value = r.value();
        r.space();
        if (r.at < text.length()) throw r.fail("text after the value");
        return value;
    }

    private static final class Reader {
        final String s;
        int at;

        Reader(String s) {
            this.s = s;
        }

        IllegalArgumentException fail(String what) {
            return new IllegalArgumentException(what + " at " + at);
        }

        void space() {
            while (at < s.length() && " \t\r\n".indexOf(s.charAt(at)) >= 0) at++;
        }

        boolean take(String word) {
            if (!s.startsWith(word, at)) return false;
            at += word.length();
            return true;
        }

        Object value() {
            space();
            if (at >= s.length()) throw fail("no value");
            char c = s.charAt(at);
            if (c == '{') return object();
            if (c == '[') return array();
            if (c == '"') return string();
            if (take("true")) return Boolean.TRUE;
            if (take("false")) return Boolean.FALSE;
            if (take("null")) return null;
            return number();
        }

        Map<String, Object> object() {
            at++;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            space();
            if (take("}")) return m;
            while (true) {
                space();
                if (at >= s.length() || s.charAt(at) != '"') throw fail("no key");
                String key = string();
                space();
                if (!take(":")) throw fail("no colon");
                m.put(key, value());
                space();
                if (take("}")) return m;
                if (!take(",")) throw fail("no comma");
            }
        }

        List<Object> array() {
            at++;
            List<Object> list = new ArrayList<Object>();
            space();
            if (take("]")) return list;
            while (true) {
                list.add(value());
                space();
                if (take("]")) return list;
                if (!take(",")) throw fail("no comma");
            }
        }

        String string() {
            at++;
            StringBuilder b = new StringBuilder();
            while (true) {
                if (at >= s.length()) throw fail("an unended string");
                char c = s.charAt(at++);
                if (c == '"') return b.toString();
                if (c != '\\') {
                    b.append(c);
                    continue;
                }
                if (at >= s.length()) throw fail("an unended string");
                char e = s.charAt(at++);
                switch (e) {
                    case 'b': b.append('\b'); break;
                    case 'f': b.append('\f'); break;
                    case 'n': b.append('\n'); break;
                    case 'r': b.append('\r'); break;
                    case 't': b.append('\t'); break;
                    case 'u':
                        if (at + 4 > s.length()) throw fail("a short \\u escape");
                        try {
                            b.append((char) Integer.parseInt(s.substring(at, at + 4), 16));
                        } catch (NumberFormatException x) {
                            throw fail("a bad \\u escape");
                        }
                        at += 4;
                        break;
                    default: b.append(e);
                }
            }
        }

        Number number() {
            int start = at;
            while (at < s.length() && "+-0123456789.eE".indexOf(s.charAt(at)) >= 0) at++;
            String n = s.substring(start, at);
            if (n.isEmpty()) throw fail("not a value");
            try {
                if (n.indexOf('.') < 0 && n.indexOf('e') < 0 && n.indexOf('E') < 0) return Long.valueOf(n);
                return Double.valueOf(n);
            } catch (NumberFormatException x) {
                throw fail("a bad number");
            }
        }
    }

    /** A new list, for building arrays. */
    static List<Object> list() {
        return new ArrayList<Object>();
    }
}
