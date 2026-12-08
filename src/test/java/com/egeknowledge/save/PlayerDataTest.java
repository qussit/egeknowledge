package com.egeknowledge.save;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerDataTest {

    private static final Gson GSON = new Gson();

    @Test
    void roundTripsThroughJson() {
        PlayerData d = new PlayerData();
        d.enabledTopics.remove(5);
        d.difficulty = "hard";
        d.attempts = 5;
        d.correct = 7;
        d.solved = 10;
        d.bestStreak = 3;
        d.recordOutcome(1, "correct", 1000);
        d.remember("q1");
        d.addHistory(new PlayerData.HistoryEntry("q1", 1, "s", "correct", 1000, 12345));

        String json = GSON.toJson(d);
        PlayerData back = GSON.fromJson(json, PlayerData.class);
        back.ensureDefaults();

        assertEquals(7, back.correct);
        assertEquals(10, back.solved);
        assertEquals(3, back.bestStreak);
        assertEquals("hard", back.difficulty);
        assertEquals(5, back.attempts);
        assertTrue(!back.enabledTopics.contains(5));
        assertEquals(1, back.topic(1).correct);
        assertEquals(1, back.history.size());
    }

    @Test
    void resetKeepsSettings() {
        PlayerData d = new PlayerData();
        d.difficulty = "easy";
        d.correct = 5;
        d.resetStatistics();
        assertEquals("easy", d.difficulty);
        assertEquals(0, d.correct);
        assertEquals(0, d.bestStreak);
    }
}
