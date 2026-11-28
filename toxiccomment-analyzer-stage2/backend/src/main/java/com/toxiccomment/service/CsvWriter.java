package com.toxiccomment.service;

import java.util.List;

/** Минимальный CSV-писатель с защитой от CSV/formula injection (комментарии — недоверенный ввод). */
public final class CsvWriter {
    private final StringBuilder sb = new StringBuilder("\uFEFF");   // BOM, чтобы Excel открыл кириллицу

    public void row(List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(cells.get(i));
        }
        sb.append("\r\n");
    }

    /** Текстовая ячейка: экранирование + защита от формул (=, +, -, @). */
    public static String text(String value) {
        if (value == null) return "";
        String v = value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) v = "'" + v;
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    public byte[] toBytes() {
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
}
