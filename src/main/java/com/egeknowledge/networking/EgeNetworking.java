package com.egeknowledge.networking;

import com.egeknowledge.data.Question;
import com.google.gson.Gson;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Packet ids and the small JSON payloads exchanged between server and client.
 * Complex payloads are serialised as JSON strings over a single buffer write
 * to keep the network layer small and easy to extend.
 */
public final class EgeNetworking {

    public static final String NAMESPACE = "egeknowledge";
    public static final Gson GSON = new Gson();

    // server -> client
    public static final ResourceLocation OPEN_QUESTION = id("open_question");
    public static final ResourceLocation QUESTION_RESULT = id("question_result");
    public static final ResourceLocation OPEN_STATS = id("open_stats");
    public static final ResourceLocation OPEN_TOPICS = id("open_topics");

    // client -> server
    public static final ResourceLocation ANSWER = id("answer");
    public static final ResourceLocation SKIP = id("skip");
    public static final ResourceLocation REQUEST_STATS = id("request_stats");
    public static final ResourceLocation REQUEST_TOPICS = id("request_topics");
    public static final ResourceLocation SAVE_SETTINGS = id("save_settings");
    public static final ResourceLocation RESET_STATS = id("reset_stats");

    private static ResourceLocation id(String path) {
        return new ResourceLocation(NAMESPACE, path);
    }

    // --- payloads -------------------------------------------------------------

    public static final class QuestionDto {
        public String sessionId;
        public int attempts;
        public Question question;

        public QuestionDto(String sessionId, int attempts, Question question) {
            this.sessionId = sessionId;
            this.attempts = attempts;
            this.question = question;
        }
    }

    public static final class ResultDto {
        public String sessionId;
        public boolean resolved;
        public boolean correct;
        public boolean skipped;
        public int attemptsLeft;
        public String correctAnswer;
        public String message;
        public List<String> rewardLines = new ArrayList<>();
        public int xp;
    }

    public static final class AnswerDto {
        public String sessionId;
        public List<String> answers = new ArrayList<>();
    }

    public static final class SkipDto {
        public String sessionId;
    }

    public static final class SettingsDto {
        public List<Integer> enabledTopics = new ArrayList<>();
        public String difficulty = "any";
        public List<String> sources = new ArrayList<>();
        public boolean randomOrder = true;
        public boolean avoidRecent = true;
        public int attempts = 3;
    }

    public static final class StatsDto {
        public int solved;
        public int correct;
        public int wrong;
        public int skipped;
        public int accuracy;
        public long avgTimeMs;
        public int bestStreak;
        public int currentStreak;
        public List<TopicRowDto> topics = new ArrayList<>();
        public List<HistoryDto> history = new ArrayList<>();
    }

    public static final class TopicRowDto {
        public int number;
        public int correct;
        public int wrong;
        public int skipped;
    }

    public static final class HistoryDto {
        public int number;
        public String source;
        public String outcome;
        public long ms;
    }

    public static final class TopicsDto {
        public SettingsDto settings = new SettingsDto();
        public List<String> availableSources = new ArrayList<>();
    }
}
