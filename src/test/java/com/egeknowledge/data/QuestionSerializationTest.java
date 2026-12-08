package com.egeknowledge.data;

import com.egeknowledge.networking.EgeNetworking;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionSerializationTest {

    private static final Gson GSON = EgeNetworking.GSON;

    @Test
    void everyBuiltInQuestionRoundTripsThroughJson() throws Exception {
        QuestionDatabase db = QuestionDatabase.loadBuiltIn();
        assertTrue(db.size() >= 20, "expected at least 20 built-in tasks, got " + db.size());
        for (Question q : db.all()) {
            // a Gson serialization failure here would be silent in-game
            String json = GSON.toJson(q);
            Question back = GSON.fromJson(json, Question.class);
            assertEquals(q.getId(), back.getId());
            assertEquals(q.getText(), back.getText());
            assertEquals(q.getAnswers(), back.getAnswers());
        }
    }

    @Test
    void questionDtoRoundTrips() {
        Question q = QuestionDatabase.loadBuiltIn().all().get(0);
        EgeNetworking.QuestionDto dto = new EgeNetworking.QuestionDto(q.getId(), 3, q);
        String json = GSON.toJson(dto);
        assertTrue(json.contains("question"));
        EgeNetworking.QuestionDto back = GSON.fromJson(json, EgeNetworking.QuestionDto.class);
        assertNotNull(back.question);
        assertEquals(q.getId(), back.question.getId());
        assertEquals(3, back.attempts);
    }
}
