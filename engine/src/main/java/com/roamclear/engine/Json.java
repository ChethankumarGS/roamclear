package com.roamclear.engine;

/** Tiny JSON writer for the demo snapshots consumed by the analytics portal. */
public final class Json {
    private Json() {}

    public static String esc(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                default: b.append(c);
            }
        }
        return b.append('"').toString();
    }

    public static String obj(String... kvs) {
        StringBuilder b = new StringBuilder("{");
        for (int i = 0; i < kvs.length; i += 2) {
            if (i > 0) b.append(',');
            b.append(esc(kvs[i])).append(':').append(kvs[i + 1]);
        }
        return b.append('}').toString();
    }

    public static String num(double d) {
        return String.format(java.util.Locale.ROOT, "%.2f", d);
    }
}
