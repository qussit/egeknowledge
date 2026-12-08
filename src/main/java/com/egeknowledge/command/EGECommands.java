package com.egeknowledge.command;

import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.mod.ConfigManager;
import com.egeknowledge.mod.EgeServer;
import com.egeknowledge.mod.QuestionManager;
import com.egeknowledge.networking.ServerNetworking;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /ege} command family: open the statistics screen, the "Мой ЕГЭ"
 * settings, reset statistics, and reload the external task database.
 */
public final class EGECommands {

    private EGECommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ege")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[EGE Knowledge] §f/ege stats — статистика · /ege topics — Мой ЕГЭ · /ege reset — сбросить статистику · /ege reload — перечитать задания"), false);
                    return 1;
                })
                .then(Commands.literal("stats")
                        .executes(ctx -> openStats(ctx.getSource())))
                .then(Commands.literal("topics")
                        .executes(ctx -> openTopics(ctx.getSource())))
                .then(Commands.literal("reset")
                        .executes(ctx -> reset(ctx.getSource())))
                .then(Commands.literal("reload")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> reload(ctx.getSource())))
        );
    }

    private static int openStats(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Эту команду может выполнить только игрок."));
            return 0;
        }
        ServerNetworking.sendStats(player);
        return 1;
    }

    private static int openTopics(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Эту команду может выполнить только игрок."));
            return 0;
        }
        ServerNetworking.sendTopics(player);
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Эту команду может выполнить только игрок."));
            return 0;
        }
        EgeServer.data.reset(player.getUUID());
        ServerNetworking.sendStats(player);
        source.sendSuccess(() -> Component.literal("§a[EGE Knowledge] Статистика сброшена."), false);
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        if (EgeServer.configDir == null) {
            source.sendFailure(Component.literal("Конфигурация ещё не загружена."));
            return 0;
        }
        QuestionDatabase questions = ConfigManager.loadQuestions(EgeServer.configDir);
        EgeServer.questions = questions;
        EgeServer.questionManager = new QuestionManager(questions);
        int size = questions.size();
        source.sendSuccess(() -> Component.literal("§a[EGE Knowledge] Загружено заданий: " + size
                + (questions.loadProblems().isEmpty() ? "" : " (проблем: " + questions.loadProblems().size() + ")")), false);
        return 1;
    }
}
