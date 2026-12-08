package com.egeknowledge.mod;

import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.reward.RewardConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads user-editable configuration and the task database from the
 * {@code config/egeknowledge/} folder. Files are auto-generated with defaults
 * when missing, and a broken file falls back to defaults instead of crashing.
 */
public final class ConfigManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String FOLDER = "egeknowledge";
    public static final String REWARDS_FILE = "rewards.json";
    public static final String QUESTIONS_DIR = "questions";

    private ConfigManager() {}

    public static Path baseDir(Path configRoot) {
        return configRoot.resolve(FOLDER);
    }

    public static RewardConfig loadRewardConfig(Path configRoot) {
        Path dir = baseDir(configRoot);
        Path file = dir.resolve(REWARDS_FILE);
        if (Files.isRegularFile(file)) {
            try {
                return GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), RewardConfig.class);
            } catch (Exception ignored) {
                // fall through to defaults
            }
        }
        // generate the default file so the user can edit it
        try {
            Files.createDirectories(dir);
            Files.writeString(file, GSON.toJson(RewardConfig.defaults()), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
        return RewardConfig.defaults();
    }

    public static QuestionDatabase loadQuestions(Path configRoot) {
        QuestionDatabase builtIn = QuestionDatabase.loadBuiltIn();
        Path externalDir = baseDir(configRoot).resolve(QUESTIONS_DIR);
        QuestionDatabase external = QuestionDatabase.loadExternal(externalDir);
        builtIn.merge(external);
        return builtIn;
    }
}
