package com.egeknowledge.data;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Local, offline answer checking. There is intentionally no single universal
 * check: every {@link AnswerType} has its own logic, and the normalisation
 * rules (trimming, separators, numeric formats) are tailored per type.
 */
public final class AnswerChecker {

    private static final Pattern INTEGER_TOKEN = Pattern.compile("-?\\d+");
    private static final Pattern SPLITTER = Pattern.compile("[,;\\s]+");

    private AnswerChecker() {}

    public static final class Result {
        public final boolean correct;
        public final String userNormalized;
        public final String expected;

        public Result(boolean correct, String userNormalized, String expected) {
            this.correct = correct;
            this.userNormalized = userNormalized;
            this.expected = expected;
        }
    }

    /**
     * @param question     the task
     * @param userAnswers  one entry per input field (for NUMBER/STRING/NUMBERS/STRINGS
     *                     exactly one entry is expected; for FIELDS — answerCount entries)
     */
    public static Result check(Question question, List<String> userAnswers) {
        if (question == null || userAnswers == null) return new Result(false, "", "");
        AnswerType type = question.getAnswerType();
        switch (type) {
            case NUMBER:
                return checkNumber(question, userAnswers.isEmpty() ? "" : userAnswers.get(0));
            case STRING:
                return checkString(question, userAnswers.isEmpty() ? "" : userAnswers.get(0));
            case NUMBERS:
                return checkNumbers(question, userAnswers.isEmpty() ? "" : userAnswers.get(0));
            case STRINGS:
                return checkStrings(question, userAnswers.isEmpty() ? "" : userAnswers.get(0));
            case FIELDS:
                return checkFields(question, userAnswers);
            default:
                return new Result(false, join(userAnswers), join(question.getAnswers()));
        }
    }

    private static Result checkNumber(Question q, String raw) {
        String norm = normalizeNumber(raw);
        boolean ok = false;
        for (String expected : q.getAnswers()) {
            if (numbersEqual(norm, normalizeNumber(expected))) { ok = true; break; }
        }
        return new Result(ok, norm, join(q.getAnswers()));
    }

    private static Result checkString(Question q, String raw) {
        String norm = normalizeString(raw);
        boolean ok = false;
        for (String expected : q.getAnswers()) {
            if (norm.equals(normalizeString(expected))) { ok = true; break; }
        }
        return new Result(ok, norm, join(q.getAnswers()));
    }

    private static Result checkNumbers(Question q, String raw) {
        List<String> user = extractIntegers(raw);
        List<String> expected = new ArrayList<>();
        for (String e : q.getAnswers()) expected.add(normalizeNumber(e));
        boolean ok = q.isOrdered() ? user.equals(expected) : multisetEqual(user, expected);
        return new Result(ok, String.join(" ", user), String.join(" ", expected));
    }

    private static Result checkStrings(Question q, String raw) {
        List<String> user = splitStrings(raw);
        List<String> expected = new ArrayList<>();
        for (String e : q.getAnswers()) expected.add(normalizeString(e));
        boolean ok = q.isOrdered() ? user.equals(expected) : multisetEqual(user, expected);
        return new Result(ok, String.join(" ", user), String.join(" ", expected));
    }

    private static Result checkFields(Question q, List<String> user) {
        int count = q.getAnswerCount();
        List<String> expected = q.getAnswers();
        boolean all = true;
        List<String> userNorm = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String u = i < user.size() ? user.get(i) : "";
            String e = i < expected.size() ? expected.get(i) : "";
            userNorm.add(normalizeSmart(u));
            if (!smartEquals(u, e)) all = false;
        }
        return new Result(all, String.join(" | ", userNorm), String.join(" | ", expected));
    }

    // --- normalisation helpers -------------------------------------------------

    private static String normalizeNumber(String s) {
        if (s == null) return "";
        String t = s.trim();
        // collapse any internal whitespace and thousands separators
        t = t.replace(" ", "").replace("\u00a0", "").replace("_", "");
        return t;
    }

    private static boolean numbersEqual(String a, String b) {
        if (a.equals(b)) return true;
        try {
            return new BigInteger(a).equals(new BigInteger(b));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String normalizeString(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeSmart(String s) {
        String t = s == null ? "" : s.trim();
        if (INTEGER_TOKEN.matcher(t).matches()) return normalizeNumber(t);
        return normalizeString(t);
    }

    private static boolean smartEquals(String user, String expected) {
        String u = user == null ? "" : user.trim();
        String e = expected == null ? "" : expected.trim();
        if (INTEGER_TOKEN.matcher(u).matches() && INTEGER_TOKEN.matcher(e).matches()) {
            return numbersEqual(normalizeNumber(u), normalizeNumber(e));
        }
        return normalizeString(u).equals(normalizeString(e));
    }

    private static List<String> extractIntegers(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        Matcher m = INTEGER_TOKEN.matcher(s);
        while (m.find()) out.add(normalizeNumber(m.group()));
        return out;
    }

    private static List<String> splitStrings(String s) {
        List<String> out = new ArrayList<>();
        if (s == null || s.trim().isEmpty()) return out;
        for (String part : SPLITTER.split(s.trim())) {
            if (!part.isEmpty()) out.add(normalizeString(part));
        }
        return out;
    }

    private static boolean multisetEqual(List<String> a, List<String> b) {
        if (a.size() != b.size()) return false;
        List<String> copy = new ArrayList<>(b);
        for (String v : a) {
            if (!copy.remove(v)) return false;
        }
        return true;
    }

    private static String join(List<String> list) {
        if (list == null) return "";
        return String.join(", ", list);
    }
}
