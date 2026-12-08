package com.egeknowledge.mod;

import com.egeknowledge.data.AnswerChecker;
import com.egeknowledge.data.Question;
import com.egeknowledge.networking.EgeNetworking;
import com.egeknowledge.reward.RewardManager;
import com.egeknowledge.save.PlayerData;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side sleep handler. Intercepts the moment a player would fall asleep,
 * shows them a task, and only puts them to bed after the task is resolved or
 * skipped. All answer checking and rewards happen here (server-authoritative);
 * the client never grants itself anything.
 */
public final class SleepManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("egeknowledge");

    public static final class Session {
        public final Question question;
        public final BlockPos pos;       // null for on-demand (no bed)
        public final boolean sleepAfter; // put the player to bed after resolving
        public final long startMs;
        public final int attempts; // -1 = unlimited
        public int attemptsUsed;
        public boolean resolved;

        public Session(Question question, BlockPos pos, long startMs, int attempts, boolean sleepAfter) {
            this.question = question;
            this.pos = pos;
            this.startMs = startMs;
            this.attempts = attempts;
            this.sleepAfter = sleepAfter;
        }

        public int attemptsLeft() {
            if (attempts < 0) return -1;
            return Math.max(0, attempts - attemptsUsed);
        }
    }

    private final Set<UUID> bypass = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, Long> onDemandCooldown = new ConcurrentHashMap<>();

    /** Minimum delay between two on-demand tasks, to keep rewards balanced. */
    private static final long ON_DEMAND_COOLDOWN_MS = 30_000L;

    /**
     * Called from the mixin at the start of {@code startSleepInBed}.
     * @return true when the sleep must be cancelled (the task screen was shown).
     */
    public boolean onSleepAttempt(ServerPlayer player, BlockPos pos) {
        if (!EgeServer.ready()) return false;
        UUID id = player.getUUID();

        if (bypass.remove(id)) return false; // we deliberately re-issued sleep

        if (player.isSleeping() || player.isDeadOrDying()) return false;

        Level level = player.level();
        if (!level.dimensionType().bedWorks()) return false;
        if (!level.isNight() && !level.isThundering()) {
            LOGGER.info("[EGE Knowledge] Сон не перехвачен: сейчас не ночь (time={})", level.getDayTime() % 24000L);
            return false;
        }

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) {
            LOGGER.info("[EGE Knowledge] Сон не перехвачен: в позиции {} нет кровати", pos);
            return false;
        }

        // Replicate the hostile-mob check so we do not offer a task when the
        // player cannot actually sleep; leave the rest to vanilla.
        if (!player.isCreative()) {
            AABB box = new AABB(pos).inflate(8.0D, 5.0D, 8.0D);
            boolean monstersNearby = !level.getEntitiesOfClass(Mob.class, box,
                    m -> m.getType().getCategory() == MobCategory.MONSTER).isEmpty();
            if (monstersNearby) return false;
        }

        PlayerData data = EgeServer.data.getOrCreate(id);

        Question question = EgeServer.questionManager.pick(data);
        if (question == null) {
            EgeServer.data.markDirty(id);
            player.sendSystemMessage(Component.literal("§e[EGE Knowledge] Нет заданий по выбранным темам — сегодня можно спать без задания."));
            return false;
        }

        data.remember(question.getId());
        EgeServer.data.markDirty(id);

        Session session = new Session(question, pos, System.currentTimeMillis(), data.attempts, true);
        sessions.put(id, session);
        sendOpenQuestion(player, session.question, session.attempts);
        LOGGER.info("[EGE Knowledge] Перехват сна: игрок {}, задание {}", player.getGameProfile().getName(), question.getId());
        return true;
    }

    /**
     * Starts a task on demand (via a command), with a short cooldown. There is
     * no bed to return to, so the player is not put to sleep afterwards.
     * @return the chosen question id, or null when unavailable / on cooldown.
     */
    public String startOnDemand(ServerPlayer player) {
        if (!EgeServer.ready()) return null;
        UUID id = player.getUUID();
        if (sessions.containsKey(id)) return null; // already solving
        long now = System.currentTimeMillis();
        Long last = onDemandCooldown.get(id);
        if (last != null && now - last < ON_DEMAND_COOLDOWN_MS) {
            long left = (ON_DEMAND_COOLDOWN_MS - (now - last)) / 1000L + 1;
            player.sendSystemMessage(Component.literal("§e[EGE Knowledge] Подождите ещё " + left + " с."));
            return null;
        }
        PlayerData data = EgeServer.data.getOrCreate(id);
        Question question = EgeServer.questionManager.pick(data);
        if (question == null) {
            player.sendSystemMessage(Component.literal("§e[EGE Knowledge] Нет заданий по выбранным темам."));
            return null;
        }
        onDemandCooldown.put(id, now);
        data.remember(question.getId());
        EgeServer.data.markDirty(id);

        Session session = new Session(question, null, System.currentTimeMillis(), data.attempts, false);
        sessions.put(id, session);
        sendOpenQuestion(player, session.question, session.attempts);
        LOGGER.info("[EGE Knowledge] Задание по команде: игрок {}, задание {}", player.getGameProfile().getName(), question.getId());
        return question.getId();
    }

    public void onAnswer(ServerPlayer player, String sessionId, List<String> answers) {
        Session s = sessions.get(player.getUUID());
        if (s == null || s.resolved || !s.question.getId().equals(sessionId)) return;

        AnswerChecker.Result result = AnswerChecker.check(s.question, answers);
        PlayerData data = EgeServer.data.getOrCreate(player.getUUID());

        if (result.correct) {
            s.resolved = true;
            long ms = System.currentTimeMillis() - s.startMs;
            data.solved++;
            data.correct++;
            data.recordOutcome(s.question.getNumber(), "correct", ms);
            data.addHistory(new PlayerData.HistoryEntry(s.question.getId(), s.question.getNumber(),
                    s.question.getSource(), "correct", ms, System.currentTimeMillis()));
            RewardManager.Grant grant = EgeServer.rewards.grant(player, s.question, data);
            EgeServer.data.save(player.getUUID());

            if (s.sleepAfter && s.pos != null) finishSleep(player, s.pos);
            sendResult(player, s, true, true, false, 0, null, grant);
            sessions.remove(player.getUUID());
            return;
        }

        s.attemptsUsed++;
        int left = s.attemptsLeft();
        if (left == 0) {
            // attempts exhausted: reveal the answer, mark as failed
            s.resolved = true;
            long ms = System.currentTimeMillis() - s.startMs;
            data.solved++;
            data.wrong++;
            data.recordOutcome(s.question.getNumber(), "wrong", ms);
            data.addHistory(new PlayerData.HistoryEntry(s.question.getId(), s.question.getNumber(),
                    s.question.getSource(), "wrong", ms, System.currentTimeMillis()));
            EgeServer.data.save(player.getUUID());

            if (s.sleepAfter && s.pos != null) finishSleep(player, s.pos);
            sendResult(player, s, true, false, false, 0, String.join(", ", s.question.getAnswers()), null);
            sessions.remove(player.getUUID());
        } else {
            // wrong but still has attempts
            sendResult(player, s, false, false, false, left, null, null);
        }
    }

    public void onSkip(ServerPlayer player, String sessionId) {
        Session s = sessions.get(player.getUUID());
        if (s == null || s.resolved || !s.question.getId().equals(sessionId)) return;
        s.resolved = true;
        long ms = System.currentTimeMillis() - s.startMs;
        PlayerData data = EgeServer.data.getOrCreate(player.getUUID());
        data.solved++;
        data.skipped++;
        data.recordOutcome(s.question.getNumber(), "skipped", ms);
        data.addHistory(new PlayerData.HistoryEntry(s.question.getId(), s.question.getNumber(),
                s.question.getSource(), "skipped", ms, System.currentTimeMillis()));
        EgeServer.data.save(player.getUUID());

        if (s.sleepAfter && s.pos != null) finishSleep(player, s.pos);
        sendResult(player, s, true, false, true, 0, null, null);
        sessions.remove(player.getUUID());
    }

    /** Re-issues the real sleep with the interception bypassed. */
    private void finishSleep(ServerPlayer player, BlockPos pos) {
        bypass.add(player.getUUID());
        try {
            com.mojang.datafixers.util.Either<Player.BedSleepingProblem, net.minecraft.util.Unit> outcome =
                    player.startSleepInBed(pos);
            outcome.left().ifPresent(problem -> {
                if (problem.getMessage() != null) {
                    player.sendSystemMessage(Component.literal("§e[EGE Knowledge] Ложись спать ещё раз — сейчас не получилось."));
                }
            });
        } catch (Exception ignored) {
        }
    }

    public void clear(UUID id) {
        sessions.remove(id);
        bypass.remove(id);
    }

    public void clearAll() {
        sessions.clear();
        bypass.clear();
    }

    // --- networking -----------------------------------------------------------

    /** Sends the "open task screen" packet to a player. Static so it can be reused by diagnostics. */
    public static void sendOpenQuestion(ServerPlayer player, Question question, int attempts) {
        EgeNetworking.QuestionDto dto = new EgeNetworking.QuestionDto(question.getId(), attempts, question);
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeUtf(EgeNetworking.GSON.toJson(dto));
        ServerPlayNetworking.send(player, EgeNetworking.OPEN_QUESTION, buf);
        LOGGER.info("[EGE Knowledge] open_question -> {}", player.getGameProfile().getName());
    }

    private void sendResult(ServerPlayer player, Session s, boolean resolved, boolean correct, boolean skipped,
                            int attemptsLeft, String correctAnswer, RewardManager.Grant grant) {
        EgeNetworking.ResultDto dto = new EgeNetworking.ResultDto();
        dto.sessionId = s.question.getId();
        dto.resolved = resolved;
        dto.correct = correct;
        dto.skipped = skipped;
        dto.attemptsLeft = attemptsLeft;
        dto.correctAnswer = correctAnswer;
        if (grant != null) {
            dto.rewardLines = grant.lines;
            dto.xp = grant.xp;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeUtf(EgeNetworking.GSON.toJson(dto));
        ServerPlayNetworking.send(player, EgeNetworking.QUESTION_RESULT, buf);
    }
}
