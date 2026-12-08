package com.egeknowledge.networking;

import com.egeknowledge.screen.QuestionScreen;
import com.egeknowledge.screen.StatisticsScreen;
import com.egeknowledge.screen.TopicsScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client side of the protocol: opens the task / statistics / settings screens
 * and routes server results back to the currently open task screen.
 */
public final class ClientNetworking {

    private static QuestionScreen activeQuestionScreen;

    private ClientNetworking() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.OPEN_QUESTION,
                (client, handler, buf, sender) -> {
                    EgeNetworking.QuestionDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.QuestionDto.class);
                    QuestionScreen screen = new QuestionScreen(dto);
                    activeQuestionScreen = screen;
                    client.setScreen(screen);
                });

        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.QUESTION_RESULT,
                (client, handler, buf, sender) -> {
                    EgeNetworking.ResultDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.ResultDto.class);
                    if (activeQuestionScreen != null && activeQuestionScreen.getSessionId().equals(dto.sessionId)) {
                        activeQuestionScreen.onResult(dto);
                    } else if (dto.resolved && dto.correct) {
                        client.player.displayClientMessage(Component.literal("§a[EGE Knowledge] Правильный ответ!"), false);
                    }
                });

        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.OPEN_STATS,
                (client, handler, buf, sender) -> {
                    EgeNetworking.StatsDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.StatsDto.class);
                    client.setScreen(new StatisticsScreen(dto));
                });

        ClientPlayNetworking.registerGlobalReceiver(EgeNetworking.OPEN_TOPICS,
                (client, handler, buf, sender) -> {
                    EgeNetworking.TopicsDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.TopicsDto.class);
                    client.setScreen(new TopicsScreen(dto));
                });
    }

    public static void releaseQuestionScreen(QuestionScreen screen) {
        if (activeQuestionScreen == screen) activeQuestionScreen = null;
    }
}
