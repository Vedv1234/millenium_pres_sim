package com.millenium.presidentsim.domain.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Symmetric relation matrix between countries. Key is the two country IDs joined with "|"
 * in lexical order, so get(A, B) == get(B, A). Values are clamped to [-100, 100].
 */
public class Relations {
    public Map<String, Integer> matrix = new HashMap<>();

    public Relations() {}

    private static String key(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }

    public int get(String a, String b) {
        Integer v = matrix.get(key(a, b));
        return v == null ? 0 : v;
    }

    public void set(String a, String b, int v) {
        if (v > 100) v = 100; else if (v < -100) v = -100;
        matrix.put(key(a, b), v);
    }

    public void adjust(String a, String b, int delta) {
        set(a, b, get(a, b) + delta);
    }
}
