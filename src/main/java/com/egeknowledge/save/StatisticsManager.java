package com.egeknowledge.save;

import java.util.ArrayList;
import java.util.List;

/**
 * Derived statistics. Pure functions over {@link PlayerData}: accuracy,
 * average time, best streak and per-topic progress. Used to build the payload
 * shown by the statistics screen.
 */
public final class StatisticsManager {

    private StatisticsManager() {}

    public static int attempts(PlayerData d) {
        return d == null ? 0 : d.correct + d.wrong;
    }

    public static int accuracyPercent(PlayerData d) {
        int a = attempts(d);
        if (a == 0) return 0;
        return (int) Math.round(d.correct * 100.0 / a);
    }

    public static long averageTimeMs(PlayerData d) {
        if (d == null || d.timedCount == 0) return 0;
        return d.totalSolveMs / d.timedCount;
    }

    public static final class TopicRow {
        public final int number;
        public final int correct;
        public final int wrong;
        public final int skipped;

        public TopicRow(int number, int correct, int wrong, int skipped) {
            this.number = number;
            this.correct = correct;
            this.wrong = wrong;
            this.skipped = skipped;
        }
    }

    public static List<TopicRow> topicRows(PlayerData d) {
        List<TopicRow> out = new ArrayList<>();
        if (d == null) return out;
        for (int i = 1; i <= 27; i++) {
            PlayerData.TopicStat t = d.topics.get(String.valueOf(i));
            if (t == null) continue;
            out.add(new TopicRow(i, t.correct, t.wrong, t.skipped));
        }
        return out;
    }
}
