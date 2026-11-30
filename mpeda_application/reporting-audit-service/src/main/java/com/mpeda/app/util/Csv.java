package com.mpeda.app.util;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** RFC 4180 style CSV writer. */
public final class Csv {

    private Csv() {
    }

    public static String write(List<String> columns, List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder();
        appendLine(sb, columns);
        for (Map<String, Object> row : rows) {
            List<String> cells = columns.stream().map(c -> text(row.get(c))).toList();
            appendLine(sb, cells);
        }
        return sb.toString();
    }

    private static String text(Object v) {
        if (v == null) {
            return "";
        }
        return v instanceof BigDecimal bd ? bd.toPlainString() : v.toString();
    }

    private static void appendLine(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells.get(i)));
        }
        sb.append("\r\n");
    }

    private static String escape(String s) {
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }
}
