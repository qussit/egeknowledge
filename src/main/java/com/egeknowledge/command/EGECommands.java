package com.egeknowledge.command;

import com.egeknowledge.data.Question;
import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.mod.ConfigManager;
import com.egeknowledge.mod.EgeServer;
import com.egeknowledge.mod.QuestionManager;
import com.egeknowledge.mod.SleepManager;
import com.egeknowledge.networking.ServerNetworking;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /ege} command family: open the statistics screen, the "Мой ЕГЭ"
 * settings, reset statistics, reload the external task database, and a
 * self-test that sends a task packet directly (to isolate networking issues).
 */
public final class EGECommands {

    private EGECommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ege")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[EGE Knowledge] §f/ege task — решить задание · /ege stats · /ege topics · /ege reset · /ege reload"), false);
                    return 1;
                })
                .then(Commands.literal("stats")
                        .executes(ctx -> openStats(ctx.getSource())))
                .then(Commands.literal("topics")
                        .executes(ctx -> openTopics(ctx.getSource())))
                .then(Commands.literal("task")
                        .executes(ctx -> startTask(ctx.getSource())))
                .then(Commands.literal("reset")
                        .executes(ctx -> reset(ctx.getSource())))
                .then(Commands.literal("selftest")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> selftest(ctx.getSource())))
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

    private static int startTask(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Эту команду может выполнить только игрок."));
            return 0;
        }
        if (EgeServer.sleep == null) {
            source.sendFailure(Component.literal("Мод ещё не готов."));
            return 0;
        }
        String id = EgeServer.sleep.startOnDemand(player);
        if (id != null) {
            source.sendSuccess(() -> Component.literal("§a[EGE Knowledge] Задание открыто: " + id), false);
        }
        return id != null ? 1 : 0;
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

    /** Sends a task packet to the player directly, bypassing the sleep hook. */
    private static int selftest(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Эту команду может выполнить только игрок."));
            return 0;
        }
        if (EgeServer.questions == null || EgeServer.questions.isEmpty()) {
            source.sendFailure(Component.literal("База заданий пуста."));
            return 0;
        }
        Question q = EgeServer.questions.all().get(0);
        SleepManager.sendOpenQuestion(player, q, 3);
        source.sendSuccess(() -> Component.literal("§a[EGE Knowledge] Отправлено тестовое задание: " + q.getId()), false);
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
