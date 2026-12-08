package com.egeknowledge.networking;

import com.egeknowledge.screen.QuestionScreen;
import com.egeknowledge.screen.StatisticsScreen;
import com.egeknowledge.screen.TopicsScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client side of the protocol: opens the task / statistics / settings screens
 * and routes server results back to the currently open task screen.
 * <p>
 * Handlers run on the Netty client IO thread, so every mutation of client
 * state (opening screens, touching the open screen or the local player) is
 * scheduled onto the render thread via {@code client.execute(...)}.
 */
public final class ClientNetworking {

    private static final Logger LOGGER = LoggerFactory.getLogger("egeknowledge");
    private static QuestionScreen activeQuestionScreen;

    private ClientNetworking() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.OPEN_QUESTION,
                (client, handler, buf, sender) -> {
                    EgeNetworking.QuestionDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.QuestionDto.class);
                    LOGGER.info("[EGE Knowledge] Получен open_question ({}), поток {}", dto.sessionId, Thread.currentThread().getName());
                    client.execute(() -> {
                        QuestionScreen screen = new QuestionScreen(dto);
                        activeQuestionScreen = screen;
                        client.setScreen(screen);
                        LOGGER.info("[EGE Knowledge] Экран задания открыт ({}), поток {}", dto.sessionId, Thread.currentThread().getName());
                    });
                });

        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.QUESTION_RESULT,
                (client, handler, buf, sender) -> {
                    EgeNetworking.ResultDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.ResultDto.class);
                    client.execute(() -> {
                        if (activeQuestionScreen != null && activeQuestionScreen.getSessionId().equals(dto.sessionId)) {
                            activeQuestionScreen.onResult(dto);
                        } else if (dto.resolved && dto.correct) {
                            if (client.player != null) {
                                client.player.displayClientMessage(Component.literal("§a[EGE Knowledge] Правильный ответ!"), false);
                            }
                        }
                    });
                });

        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.OPEN_STATS,
                (client, handler, buf, sender) -> {
                    EgeNetworking.StatsDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.StatsDto.class);
                    client.execute(() -> client.setScreen(new StatisticsScreen(dto)));
                });

        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.OPEN_TOPICS,
                (client, handler, buf, sender) -> {
                    EgeNetworking.TopicsDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.TopicsDto.class);
                    client.execute(() -> client.setScreen(new TopicsScreen(dto)));
                });
    }

    public static void releaseQuestionScreen(QuestionScreen screen) {
        if (activeQuestionScreen == screen) activeQuestionScreen = null;
    }
}
