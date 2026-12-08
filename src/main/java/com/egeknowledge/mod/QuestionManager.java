package com.egeknowledge.mod;

import com.egeknowledge.data.Question;
import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.save.PlayerData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Chooses which task to show. Never substitutes a task from a different topic
 * or source: when nothing matches the player's "Мой ЕГЭ" settings, it returns
 * {@code null} and the caller tells the player (and lets them sleep normally).
 */
public final class QuestionManager {

    private final QuestionDatabase db;
    private final Random random = new Random();
    private int rotationCursor = 0;

    public QuestionManager(QuestionDatabase db) {
        this.db = db;
    }

    public Question pick(PlayerData data) {
        List<Question> pool = filter(data, true);
        if (pool.isEmpty()) pool = filter(data, false); // relax avoid-recent if everything is recent
        if (pool.isEmpty()) return null;

        if (data.randomOrder) {
            return pool.get(random.nextInt(pool.size()));
        }
        pool.sort(Comparator.comparing(Question::getId));
        int idx = Math.floorMod(rotationCursor++, pool.size());
        return pool.get(idx);
    }

    private List<Question> filter(PlayerData data, boolean respectRecent) {
        List<Question> out = new ArrayList<>();
        for (Question q : db.all()) {
            if (data.enabledTopics != null && !data.enabledTopics.contains(q.getNumber())) continue;
            if (!difficultyMatches(data.difficulty, q.getDifficulty())) continue;
            if (data.sources != null && !data.sources.isEmpty() && !data.sources.contains(q.getSourceId())) continue;
            if (respectRecent && data.avoidRecent && data.recentIds != null && data.recentIds.contains(q.getId())) continue;
            out.add(q);
        }
        return out;
    }

    /** "any" matches everything; otherwise an exact difficulty match. */
    public static boolean difficultyMatches(String filter, String questionDifficulty) {
        if (filter == null || filter.isEmpty() || filter.equalsIgnoreCase("any")) return true;
        String q = questionDifficulty == null ? "medium" : questionDifficulty;
        return filter.equalsIgnoreCase(q);
    }

    public int availableCount(PlayerData data) {
        return filter(data, true).size();
    }
}
