import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Very small JSON helper so the project needs no extra libraries. */
public class Json {

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String toJson(Student s) {
        return "{\"id\":" + s.id
                + ",\"name\":\"" + escape(s.name) + "\""
                + ",\"email\":\"" + escape(s.email) + "\""
                + ",\"phone\":\"" + escape(s.phone) + "\""
                + ",\"course\":\"" + escape(s.course) + "\""
                + ",\"year\":" + s.year + "}";
    }

    public static String toJson(List<Student> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(toJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    public static String error(String message) {
        return "{\"error\":\"" + escape(message) + "\"}";
    }

    /** Parses a flat JSON object like {"name":"Ravi","year":2} into a map of strings. */
    public static Map<String, String> parseObject(String json) {
        Map<String, String> map = new HashMap<>();
        int i = skipSpaces(json, 0);
        if (i >= json.length() || json.charAt(i) != '{') throw new IllegalArgumentException("Invalid JSON");
        i++;
        while (true) {
            i = skipSpaces(json, i);
            if (i >= json.length()) throw new IllegalArgumentException("Invalid JSON");
            if (json.charAt(i) == '}') break;
            if (json.charAt(i) == ',') { i++; continue; }

            int[] end = new int[1];
            String key = readString(json, i, end);
            i = skipSpaces(json, end[0]);
            if (i >= json.length() || json.charAt(i) != ':') throw new IllegalArgumentException("Invalid JSON");
            i = skipSpaces(json, i + 1);

            String value;
            if (i < json.length() && json.charAt(i) == '"') {
                value = readString(json, i, end);
                i = end[0];
            } else {
                int start = i;
                while (i < json.length() && ",}".indexOf(json.charAt(i)) < 0) i++;
                value = json.substring(start, i).trim();
                if (value.equals("null")) value = "";
            }
            map.put(key, value);
        }
        return map;
    }

    private static int skipSpaces(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i;
    }

    private static String readString(String s, int i, int[] end) {
        if (s.charAt(i) != '"') throw new IllegalArgumentException("Invalid JSON");
        StringBuilder sb = new StringBuilder();
        i++;
        while (i < s.length() && s.charAt(i) != '"') {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    default:  sb.append(n);
                }
            } else {
                sb.append(c);
            }
            i++;
        }
        end[0] = i + 1;
        return sb.toString();
    }
}
