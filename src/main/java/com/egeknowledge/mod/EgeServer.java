package com.egeknowledge.mod;

import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.reward.RewardManager;
import com.egeknowledge.save.DataManager;
import net.minecraft.server.MinecraftServer;

import java.nio.file.Path;

/**
 * Server-scoped singletons, set up on {@code SERVER_STARTING} and torn down on
 * {@code SERVER_STOPPED}. There is exactly one logical server per JVM, so
 * plain static fields are safe and are what the mixin and packet handlers use.
 */
public final class EgeServer {

    public static MinecraftServer server;
    public static Path configDir;
    public static QuestionDatabase questions;
    public static QuestionManager questionManager;
    public static RewardManager rewards;
    public static DataManager data;
    public static SleepManager sleep;

    private EgeServer() {}

    public static void start(MinecraftServer s, Path configDir, QuestionDatabase questions, RewardManager rewards, DataManager data) {
        server = s;
        EgeServer.configDir = configDir;
        EgeServer.questions = questions;
        EgeServer.questionManager = new QuestionManager(questions);
        EgeServer.rewards = rewards;
        EgeServer.data = data;
        EgeServer.sleep = new SleepManager();
    }

    public static void stop() {
        if (data != null) {
            data.saveAll();
        }
        if (sleep != null) {
            sleep.clearAll();
        }
        server = null;
        configDir = null;
        questions = null;
        questionManager = null;
        rewards = null;
        data = null;
        sleep = null;
    }

    public static boolean ready() {
        return server != null && data != null && sleep != null && questionManager != null;
    }
}
