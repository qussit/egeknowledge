package com.egeknowledge.save;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-player, per-world data: the player's "Мой ЕГЭ" settings and their
 * statistics. Serialised as JSON into {@code <world>/egeknowledge/players/<uuid>.json}.
 */
public final class PlayerData {

    public static final int UNLIMITED_ATTEMPTS = -1;
    public static final int DEFAULT_ATTEMPTS = 3;

    // --- "Мой ЕГЭ" settings ---------------------------------------------------

    /** Task numbers the player has "studied" (1..27). Empty = none selected. */
    public Set<Integer> enabledTopics = defaultTopics();
    /** "any" | "easy" | "medium" | "hard" */
    public String difficulty = "any";
    /** Source ids to include; empty = all sources. */
    public List<String> sources = new ArrayList<>();
    /** Pick tasks in random order instead of a rotation. */
    public boolean randomOrder = true;
    /** Avoid recently shown tasks. */
    public boolean avoidRecent = true;
    /** Number of answer attempts; {@link #UNLIMITED_ATTEMPTS} = unlimited. */
    public int attempts = DEFAULT_ATTEMPTS;

    // --- statistics -----------------------------------------------------------

    public int solved = 0;
    public int correct = 0;
    public int wrong = 0;
    public int skipped = 0;
    public long totalSolveMs = 0;
    public int timedCount = 0;
    public int currentStreak = 0;
    public int bestStreak = 0;

    /** Day (world day) of the last resolved task. In-memory only (resets on
     *  reload) so a stale value can never block a fresh session; it is set
     *  when a task is resolved, not when it is first shown. */
    public transient int lastQuestionDay = -1;

    /** Ids of the most recently shown tasks (for avoid-recent). */
    public List<String> recentIds = new ArrayList<>();

    /** Per task-number progress: "number" -> counters. */
    public Map<String, TopicStat> topics = new LinkedHashMap<>();

    /** Last shown/answered tasks, newest last. */
    public List<HistoryEntry> history = new ArrayList<>();

    public static final class TopicStat {
        public int correct = 0;
        public int wrong = 0;
        public int skipped = 0;
    }

    public static final class HistoryEntry {
        public String id;
        public int number;
        public String source;
        public String outcome; // "correct" | "wrong" | "skipped"
        public long ms;
        public long timestamp;

        public HistoryEntry() {}

        public HistoryEntry(String id, int number, String source, String outcome, long ms, long timestamp) {
            this.id = id;
            this.number = number;
            this.source = source;
            this.outcome = outcome;
            this.ms = ms;
            this.timestamp = timestamp;
        }
    }

    private static Set<Integer> defaultTopics() {
        Set<Integer> s = new LinkedHashSet<>();
        for (int i = 1; i <= 27; i++) s.add(i);
        return s;
    }

    public void ensureDefaults() {
        if (enabledTopics == null) enabledTopics = defaultTopics();
        if (difficulty == null) difficulty = "any";
        if (sources == null) sources = new ArrayList<>();
        if (recentIds == null) recentIds = new ArrayList<>();
        if (topics == null) topics = new LinkedHashMap<>();
        if (history == null) history = new ArrayList<>();
    }

    public TopicStat topic(int number) {
        return topics.computeIfAbsent(String.valueOf(number), k -> new TopicStat());
    }

    public void recordOutcome(int number, String outcome, long ms) {
        TopicStat t = topic(number);
        switch (outcome) {
            case "correct" -> t.correct++;
            case "wrong" -> t.wrong++;
            case "skipped" -> t.skipped++;
        }
        if (outcome.equals("correct")) {
            currentStreak++;
            bestStreak = Math.max(bestStreak, currentStreak);
        } else {
            currentStreak = 0;
        }
        if (ms >= 0) {
            totalSolveMs += ms;
            timedCount++;
        }
    }

    public void remember(String id) {
        recentIds.remove(id);
        recentIds.add(id);
        while (recentIds.size() > 20) recentIds.remove(0);
    }

    public void addHistory(HistoryEntry entry) {
        history.add(entry);
        while (history.size() > 50) history.remove(0);
    }

    /** Resets statistics but keeps the "Мой ЕГЭ" settings. */
    public void resetStatistics() {
        solved = 0;
        correct = 0;
        wrong = 0;
        skipped = 0;
        totalSolveMs = 0;
        timedCount = 0;
        currentStreak = 0;
        bestStreak = 0;
        lastQuestionDay = -1;
        topics.clear();
        history.clear();
        recentIds.clear();
    }
}
