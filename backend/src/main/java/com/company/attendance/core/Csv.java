package com.company.attendance.core;

public final class Csv {
    private Csv() {}

    /** Quotes a cell and neutralises spreadsheet formulas. */
    public static String cell(String value) {
        String v = value == null ? "" : value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) v = "'" + v;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
