package com.egeknowledge.reward;

import com.egeknowledge.data.Question;
import com.egeknowledge.mod.ProgressManager;
import com.egeknowledge.save.PlayerData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Balances and grants rewards. A reward tier is chosen from the player's
 * game stage, their number of solved tasks, and the task difficulty (easy
 * tasks can never reach the late tier). One weighted bundle is then picked
 * from the tier and its items are handed over safely (drop if the inventory
 * is full). Duplicate reward for the same task completion is prevented by the
 * caller (each session grants exactly once).
 */
public final class RewardManager {

    private final RewardConfig config;
    private final Random random = new Random();

    public RewardManager(RewardConfig config) {
        this.config = config == null ? RewardConfig.defaults() : config;
    }

    public RewardConfig config() {
        return config;
    }

    /**
     * Pure tier selection: gameStage 0..2, solved count, and difficulty gate.
     */
    public static int pickTier(int solved, int gameStage, String difficulty) {
        int solvedTier = Math.min(2, solved / 10);
        int candidate = Math.max(Math.max(0, gameStage), solvedTier);
        int cap = switch (difficulty == null ? "medium" : difficulty) {
            case "easy" -> 0;
            case "medium" -> 1;
            case "hard" -> 2;
            default -> 2;
        };
        return Math.min(candidate, cap);
    }

    public static final class Grant {
        public final List<String> lines = new ArrayList<>();
        public final int xp;

        public Grant(List<String> lines, int xp) {
            this.lines.addAll(lines);
            this.xp = xp;
        }
    }

    /** Grants a reward and returns a human-readable summary (empty lines if none). */
    public Grant grant(ServerPlayer player, Question question, PlayerData data) {
        int stage = ProgressManager.gameStage(player);
        int tierId = pickTier(data.solved, stage, question.getDifficulty());
        RewardConfig.Tier tier = config.tierById(tierId);
        int xp = xpBonus(question.getDifficulty());
        List<String> lines = new ArrayList<>();

        if (tier != null && !tier.bundles.isEmpty()) {
            RewardConfig.Bundle bundle = pickBundle(tier);
            for (RewardConfig.ItemEntry entry : bundle.items) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(entry.item));
                if (item == null || item == Items.AIR) continue;
                int count = Math.max(1, entry.count);
                ItemStack stack = new ItemStack(item, count);
                boolean added = player.getInventory().add(stack);
                if (!added) {
                    // inventory full: drop next to the player instead of losing the reward
                    player.drop(stack, false);
                }
                lines.add(Component.translatable(item.getDescriptionId()).getString() + " ×" + count);
            }
            xp += bundle.xp;
        }

        if (xp > 0) {
            player.giveExperiencePoints(xp);
            lines.add(xp + " опыта");
        }
        return new Grant(lines, xp);
    }

    private RewardConfig.Bundle pickBundle(RewardConfig.Tier tier) {
        int total = 0;
        for (RewardConfig.Bundle b : tier.bundles) total += Math.max(1, b.weight);
        int roll = total <= 0 ? 0 : random.nextInt(total);
        int acc = 0;
        for (RewardConfig.Bundle b : tier.bundles) {
            acc += Math.max(1, b.weight);
            if (roll < acc) return b;
        }
        return tier.bundles.get(0);
    }

    private int xpBonus(String difficulty) {
        if (config.xpBonus == null) return 0;
        return switch (difficulty == null ? "medium" : difficulty) {
            case "easy" -> Math.max(0, config.xpBonus.easy);
            case "hard" -> Math.max(0, config.xpBonus.hard);
            default -> Math.max(0, config.xpBonus.medium);
        };
    }
}
