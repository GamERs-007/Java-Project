package com.bombcat.simulation;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Quote all cells (including embedded commas, quotes, and line breaks). */
public final class Csv {
    private Csv() {}
    public static String row(Object... values) {
        return Arrays.stream(values).map(value -> "\"" + String.valueOf(value == null ? "" : value)
                .replace("\"", "\"\"") + "\"").collect(Collectors.joining(",")) + "\n";
    }
}
