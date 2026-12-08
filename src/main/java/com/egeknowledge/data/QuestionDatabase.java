package com.egeknowledge.data;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Loads and validates the task database. Built-in tasks ship inside the mod
 * jar as {@code data/egeknowledge/questions.json}; users can add or override
 * tasks by dropping JSON files (a single object or an array of objects) into
 * {@code config/egeknowledge/questions/}. Corrupted tasks are skipped and
 * reported, never crash the game.
 */
public final class QuestionDatabase {

    private static final Gson GSON = new Gson();
    public static final String BUILT_IN_RESOURCE = "data/egeknowledge/questions.json";

    private final Map<String, Question> byId = new LinkedHashMap<>();
    private final List<String> loadProblems = new ArrayList<>();

    public static QuestionDatabase empty() {
        return new QuestionDatabase();
    }

    /** Parses a JSON document (object or array) into a list of questions. */
    public static List<Question> parse(String json) {
        JsonElement root = JsonParser.parseString(json);
        List<Question> out = new ArrayList<>();
        if (root.isJsonArray()) {
            JsonArray arr = root.getAsJsonArray();
            for (JsonElement e : arr) out.add(GSON.fromJson(e, Question.class));
        } else {
            out.add(GSON.fromJson(root, Question.class));
        }
        return out;
    }

    /** Loads the bundled task list from the mod classpath. Never throws. */
    public static QuestionDatabase loadBuiltIn() {
        QuestionDatabase db = new QuestionDatabase();
        try (var in = QuestionDatabase.class.getClassLoader().getResourceAsStream(BUILT_IN_RESOURCE)) {
            if (in == null) {
                db.loadProblems.add("Встроенный файл вопросов не найден: " + BUILT_IN_RESOURCE);
                return db;
            }
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            db.addAll(parse(json), "built-in");
        } catch (Exception e) {
            db.loadProblems.add("Не удалось прочитать встроенные вопросы: " + e.getMessage());
        }
        return db;
    }

    /** Loads user-provided tasks from a directory (non-recursive, *.json). Never throws. */
    public static QuestionDatabase loadExternal(Path dir) {
        QuestionDatabase db = new QuestionDatabase();
        if (dir == null || !Files.isDirectory(dir)) return db;
        try (Stream<Path> stream = Files.list(dir)) {
            List<Path> files = stream.filter(p -> p.toString().endsWith(".json")).sorted().toList();
            for (Path p : files) {
                try {
                    String json = Files.readString(p, StandardCharsets.UTF_8);
                    db.addAll(parse(json), p.getFileName().toString());
                } catch (Exception e) {
                    db.loadProblems.add(p.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            db.loadProblems.add("Не удалось прочитать папку вопросов: " + e.getMessage());
        }
        return db;
    }

    /** Adds validated questions to the database; invalid ones are skipped and reported. */
    public void addAll(List<Question> questions, String origin) {
        for (Question q : questions) {
            if (q == null) { loadProblems.add(origin + ": null"); continue; }
            if (!q.validate()) {
                loadProblems.add(origin + ": пропущен повреждённый вопрос '" + (q.getId().isEmpty() ? "?" : q.getId()) + "'");
                continue;
            }
            if (byId.containsKey(q.getId())) {
                // user-provided tasks override built-in ones with the same id
                byId.put(q.getId(), q);
                continue;
            }
            byId.put(q.getId(), q);
        }
    }

    public void merge(QuestionDatabase other) {
        for (Map.Entry<String, Question> e : other.byId.entrySet()) byId.put(e.getKey(), e.getValue());
        loadProblems.addAll(other.loadProblems);
    }

    public Question get(String id) {
        return byId.get(id);
    }

    public List<Question> all() {
        return new ArrayList<>(byId.values());
    }

    public int size() {
        return byId.size();
    }

    public boolean isEmpty() {
        return byId.isEmpty();
    }

    /** Distinct source ids present in the database, in insertion order. */
    public Set<String> sourceIds() {
        Set<String> out = new LinkedHashSet<>();
        for (Question q : byId.values()) if (!q.getSourceId().isEmpty()) out.add(q.getSourceId());
        return out;
    }

    public List<String> loadProblems() {
        return new ArrayList<>(loadProblems);
    }
}
