package com.egeknowledge.networking;

import com.egeknowledge.data.QuestionDatabase;
import com.egeknowledge.mod.EgeServer;
import com.egeknowledge.save.PlayerData;
import com.egeknowledge.save.StatisticsManager;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * Server side of the protocol. Answer checking and rewards only ever happen
 * here; the client just sends answers/skips and receives results.
 */
public final class ServerNetworking {

    private ServerNetworking() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(EgeNetworking.ANSWER,
                (server, player, handler, buf, sender) -> {
                    EgeNetworking.AnswerDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.AnswerDto.class);
                    if (EgeServer.sleep != null) {
                        EgeServer.sleep.onAnswer(player, dto.sessionId, dto.answers == null ? List.of() : dto.answers);
                    }
                });

        ServerPlayNetworking.registerGlobalReceiver(EgeNetworking.SKIP,
                (server, player, handler, buf, sender) -> {
                    EgeNetworking.SkipDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.SkipDto.class);
                    if (EgeServer.sleep != null) EgeServer.sleep.onSkip(player, dto.sessionId);
                });

        ServerPlayNetworking.registerGlobalReceiver(EgeNetworking.REQUEST_STATS,
                (server, player, handler, buf, sender) -> sendStats(player));

        ServerPlayNetworking.registerGlobalReceiver(EgeNetworking.REQUEST_TOPICS,
                (server, player, handler, buf, sender) -> sendTopics(player));

        ServerPlayNetworking.registerGlobalReceiver(EgeNetworking.SAVE_SETTINGS,
                (server, player, handler, buf, sender) -> {
                    EgeNetworking.SettingsDto dto = EgeNetworking.GSON.fromJson(buf.readUtf(), EgeNetworking.SettingsDto.class);
                    if (EgeServer.data != null) {
                        PlayerData data = EgeServer.data.getOrCreate(player.getUUID());
                        applySettings(data, dto);
                        EgeServer.data.markDirty(player.getUUID());
                        EgeServer.data.save(player.getUUID());
                    }
                });

        ServerPlayNetworking.registerGlobalReceiver(EgeNetworking.RESET_STATS,
                (server, player, handler, buf, sender) -> {
                    if (EgeServer.data != null) EgeServer.data.reset(player.getUUID());
                    sendStats(player);
                });
    }

    public static void sendStats(ServerPlayer player) {
        if (EgeServer.data == null) return;
        PlayerData d = EgeServer.data.getOrCreate(player.getUUID());
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeUtf(EgeNetworking.GSON.toJson(statsDto(d)));
        ServerPlayNetworking.send(player, EgeNetworking.OPEN_STATS, buf);
    }

    public static void sendTopics(ServerPlayer player) {
        if (EgeServer.data == null || EgeServer.questions == null) return;
        PlayerData d = EgeServer.data.getOrCreate(player.getUUID());
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeUtf(EgeNetworking.GSON.toJson(topicsDto(d, EgeServer.questions)));
        ServerPlayNetworking.send(player, EgeNetworking.OPEN_TOPICS, buf);
    }

    // --- DTO builders ---------------------------------------------------------

    private static EgeNetworking.StatsDto statsDto(PlayerData d) {
        EgeNetworking.StatsDto s = new EgeNetworking.StatsDto();
        s.solved = d.solved;
        s.correct = d.correct;
        s.wrong = d.wrong;
        s.skipped = d.skipped;
        s.accuracy = StatisticsManager.accuracyPercent(d);
        s.avgTimeMs = StatisticsManager.averageTimeMs(d);
        s.bestStreak = d.bestStreak;
        s.currentStreak = d.currentStreak;
        for (StatisticsManager.TopicRow row : StatisticsManager.topicRows(d)) {
            EgeNetworking.TopicRowDto t = new EgeNetworking.TopicRowDto();
            t.number = row.number;
            t.correct = row.correct;
            t.wrong = row.wrong;
            t.skipped = row.skipped;
            s.topics.add(t);
        }
        // history is stored oldest-first; show newest first
        List<PlayerData.HistoryEntry> hist = d.history;
        for (int i = hist.size() - 1; i >= 0; i--) {
            PlayerData.HistoryEntry h = hist.get(i);
            EgeNetworking.HistoryDto hd = new EgeNetworking.HistoryDto();
            hd.number = h.number;
            hd.source = h.source;
            hd.outcome = h.outcome;
            hd.ms = h.ms;
            s.history.add(hd);
        }
        return s;
    }

    private static EgeNetworking.TopicsDto topicsDto(PlayerData d, QuestionDatabase db) {
        EgeNetworking.TopicsDto t = new EgeNetworking.TopicsDto();
        t.settings.enabledTopics = new ArrayList<>(d.enabledTopics);
        t.settings.difficulty = d.difficulty;
        t.settings.sources = new ArrayList<>(d.sources);
        t.settings.randomOrder = d.randomOrder;
        t.settings.avoidRecent = d.avoidRecent;
        t.settings.attempts = d.attempts;
        t.availableSources = new ArrayList<>(db.sourceIds());
        return t;
    }

    private static void applySettings(PlayerData d, EgeNetworking.SettingsDto s) {
        if (s == null) return;
        if (s.enabledTopics != null) d.enabledTopics = new LinkedHashSet<>(s.enabledTopics);
        if (s.difficulty != null && !s.difficulty.isEmpty()) d.difficulty = s.difficulty;
        if (s.sources != null) d.sources = new ArrayList<>(s.sources);
        d.randomOrder = s.randomOrder;
        d.avoidRecent = s.avoidRecent;
        d.attempts = s.attempts;
    }
}
