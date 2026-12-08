package com.egeknowledge.data;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnswerCheckerTest {

    private static final Gson GSON = new Gson();

    private static Question q(String json) {
        return GSON.fromJson(json, Question.class);
    }

    @Test
    void numberAcceptsTrimAndWhitespace() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"number\",\"answers\":[\"42\"]}");
        assertTrue(AnswerChecker.check(q, List.of("42")).correct);
        assertTrue(AnswerChecker.check(q, List.of("  42  ")).correct);
        assertTrue(AnswerChecker.check(q, List.of("042")).correct);
        assertFalse(AnswerChecker.check(q, List.of("43")).correct);
    }

    @Test
    void numberHandlesBigValues() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"number\",\"answers\":[\"1234567890123456789\"]}");
        assertTrue(AnswerChecker.check(q, List.of("1234567890123456789")).correct);
        assertFalse(AnswerChecker.check(q, List.of("1234567890123456788")).correct);
    }

    @Test
    void stringIsCaseInsensitiveAndTrimmed() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"string\",\"answers\":[\"Ответ\"]}");
        assertTrue(AnswerChecker.check(q, List.of("ответ")).correct);
        assertTrue(AnswerChecker.check(q, List.of("  ОТВЕТ ")).correct);
        assertFalse(AnswerChecker.check(q, List.of("другой")).correct);
    }

    @Test
    void numbersOrdered() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"numbers\",\"answers\":[\"2\",\"3\",\"5\"],\"ordered\":true}");
        assertTrue(AnswerChecker.check(q, List.of("2 3 5")).correct);
        assertTrue(AnswerChecker.check(q, List.of("2,3,5")).correct);
        assertFalse(AnswerChecker.check(q, List.of("3 2 5")).correct);
    }

    @Test
    void numbersUnordered() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"numbers\",\"answers\":[\"2\",\"3\",\"5\"],\"ordered\":false}");
        assertTrue(AnswerChecker.check(q, List.of("5 3 2")).correct);
        assertTrue(AnswerChecker.check(q, List.of("2 3 5")).correct);
        assertFalse(AnswerChecker.check(q, List.of("2 3 4")).correct);
    }

    @Test
    void fieldsIndependent() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"fields\",\"answerCount\":2,\"answers\":[\"3\",\"2\"]}");
        assertTrue(AnswerChecker.check(q, List.of("3", "2")).correct);
        assertTrue(AnswerChecker.check(q, List.of(" 3 ", "2")).correct);
        assertFalse(AnswerChecker.check(q, List.of("2", "3")).correct);
    }

    @Test
    void emptyAnswerIsWrong() {
        Question q = q("{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answerType\":\"number\",\"answers\":[\"42\"]}");
        assertFalse(AnswerChecker.check(q, List.of("")).correct);
    }
}
