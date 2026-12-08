package com.egeknowledge.data;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionDatabaseTest {

    @Test
    void parsesArrayAndObject() {
        List<Question> arr = QuestionDatabase.parse("[{\"id\":\"a\",\"number\":1,\"text\":\"t\",\"answers\":[\"1\"]},"
                + "{\"id\":\"b\",\"number\":2,\"text\":\"t\",\"answers\":[\"2\"]}]");
        assertEquals(2, arr.size());

        List<Question> single = QuestionDatabase.parse("{\"id\":\"c\",\"number\":3,\"text\":\"t\",\"answers\":[\"3\"]}");
        assertEquals(1, single.size());
    }

    @Test
    void skipsCorruptedQuestions() {
        QuestionDatabase db = QuestionDatabase.empty();
        db.addAll(QuestionDatabase.parse("[{\"id\":\"ok\",\"number\":1,\"text\":\"t\",\"answers\":[\"1\"]}]"), "test");
        db.addAll(QuestionDatabase.parse("[{\"id\":\"bad1\",\"number\":1,\"text\":\"t\"}]"), "test");
        db.addAll(QuestionDatabase.parse("[{\"id\":\"bad2\",\"number\":99,\"text\":\"t\",\"answers\":[\"1\"]}]"), "test");

        assertEquals(1, db.size());
        assertNotNull(db.get("ok"));
        assertTrue(!db.loadProblems().isEmpty());
    }

    @Test
    void mergeOverridesById() {
        QuestionDatabase builtIn = QuestionDatabase.empty();
        builtIn.addAll(QuestionDatabase.parse("[{\"id\":\"x\",\"number\":1,\"text\":\"old\",\"answers\":[\"1\"]}]"), "b");
        QuestionDatabase external = QuestionDatabase.empty();
        external.addAll(QuestionDatabase.parse("[{\"id\":\"x\",\"number\":1,\"text\":\"new\",\"answers\":[\"2\"]}]"), "e");
        builtIn.merge(external);
        assertEquals(1, builtIn.size());
        assertEquals("new", builtIn.get("x").getText());
    }
}
