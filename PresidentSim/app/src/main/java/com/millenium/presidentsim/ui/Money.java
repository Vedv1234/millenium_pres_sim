package com.millenium.presidentsim.ui;

public final class Money {
    private Money() {}

    public static String format(long v) {
        long abs = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        if (abs >= 1_000_000_000L) return String.format("%s$%.2fB", sign, abs / 1_000_000_000.0);
        if (abs >= 1_000_000L)     return String.format("%s$%.2fM", sign, abs / 1_000_000.0);
        if (abs >= 1_000L)         return String.format("%s$%dK", sign, abs / 1_000);
        return sign + "$" + abs;
    }
}
