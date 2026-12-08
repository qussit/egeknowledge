package com.egeknowledge.data;

/**
 * How a question's answer is checked. Each question declares its own type;
 * there is no single universal checker.
 */
public enum AnswerType {
    /** A single integer answer (the most common ЕГЭ case). */
    NUMBER,
    /** A single free-form string answer (case/whitespace-insensitive). */
    STRING,
    /** An ordered (or unordered) list of integers, separated by anything. */
    NUMBERS,
    /** A list of strings, separated by common separators. */
    STRINGS,
    /** Several independent input fields (each compared to its own answer). */
    FIELDS;

    public static AnswerType from(String raw) {
        if (raw == null) return NUMBER;
        switch (raw.trim().toLowerCase()) {
            case "number":
            case "int":
            case "integer":
                return NUMBER;
            case "string":
            case "text":
                return STRING;
            case "numbers":
            case "number_list":
            case "number-list":
                return NUMBERS;
            case "strings":
            case "string_list":
            case "string-list":
                return STRINGS;
            case "fields":
            case "multi":
                return FIELDS;
            default:
                return NUMBER;
        }
    }
}
