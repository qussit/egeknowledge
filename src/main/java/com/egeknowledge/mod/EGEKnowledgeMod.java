package com.egeknowledge.mod;

import com.egeknowledge.command.EGECommands;
import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.networking.ServerNetworking;
import com.egeknowledge.reward.RewardConfig;
import com.egeknowledge.reward.RewardManager;
import com.egeknowledge.save.DataManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Entry point. Wires up the server-scoped state (task database, reward
 * economy, per-world data) and the network + command plumbing.
 */
public final class EGEKnowledgeMod implements ModInitializer {

    public static final String MOD_ID = "egeknowledge";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ServerNetworking.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                EGECommands.register(dispatcher));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (EgeServer.sleep != null) EgeServer.sleep.clear(handler.player.getUUID());
            if (EgeServer.data != null) EgeServer.data.save(handler.player.getUUID());
        });

        ServerLifecycleEvents.SERVER_STARTING.register(this::onServerStarting);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> EgeServer.stop());
    }

    private void onServerStarting(net.minecraft.server.MinecraftServer server) {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        RewardConfig rewards = ConfigManager.loadRewardConfig(configDir);
        QuestionDatabase questions = ConfigManager.loadQuestions(configDir);
        Path worldRoot = server.getWorldPath(LevelResource.ROOT);
        DataManager data = new DataManager(worldRoot);

        EgeServer.start(server, configDir, questions, new RewardManager(rewards), data);

        LOGGER.info("[EGE Knowledge] Загружено заданий: {}", questions.size());
        for (String problem : questions.loadProblems()) {
            LOGGER.warn("[EGE Knowledge] {}", problem);
        }
    }
}
