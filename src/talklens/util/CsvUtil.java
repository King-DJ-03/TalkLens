package talklens.util;

import java.util.ArrayList;

/**
 * CSV 한 줄을 만들고 해석한다.
 * - 쉼표(,)나 큰따옴표(")가 들어간 값은 큰따옴표로 감싸고, 안의 큰따옴표는 두 번("") 쓴다.
 * - 줄바꿈은 한 줄에 저장할 수 있도록 \n 글자로 바꿔 저장하고, 읽을 때 되돌린다.
 */
public final class CsvUtil {

    private CsvUtil() {
    }

    public static String toLine(String... fields) {
        StringBuffer line = new StringBuffer();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(quote(fields[i]));
        }
        return line.toString();
    }

    public static ArrayList<String> parseLine(String line) {
        ArrayList<String> fields = new ArrayList<>();
        StringBuffer current = new StringBuffer();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"'); // "" → "
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(unescapeNewlines(current.toString()));
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(unescapeNewlines(current.toString()));
        return fields;
    }

    private static String quote(String field) {
        String value = escapeNewlines(field == null ? "" : field);
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    static String escapeNewlines(String text) {
        StringBuffer result = new StringBuffer();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                result.append("\\\\");
            } else if (c == '\n') {
                result.append("\\n");
            } else if (c != '\r') {
                result.append(c);
            }
        }
        return result.toString();
    }

    static String unescapeNewlines(String text) {
        StringBuffer result = new StringBuffer();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                if (next == 'n') {
                    result.append('\n');
                    i++;
                    continue;
                }
                if (next == '\\') {
                    result.append('\\');
                    i++;
                    continue;
                }
            }
            result.append(c);
        }
        return result.toString();
    }
}
