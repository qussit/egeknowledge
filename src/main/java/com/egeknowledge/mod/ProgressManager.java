package com.egeknowledge.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Game-progress signals used to scale rewards. Tries not to be intrusive:
 * only reads the player's equipped armour/hand to estimate how far they are.
 */
public final class ProgressManager {

    public static final int STAGE_EARLY = 0;
    public static final int STAGE_MID = 1;
    public static final int STAGE_LATE = 2;

    private ProgressManager() {}

    /** Rough progression stage: 0 = early, 1 = mid, 2 = late. */
    public static int gameStage(ServerPlayer player) {
        int best = STAGE_EARLY;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            int tier = itemTier(stack);
            if (tier > best) best = tier;
        }
        return best;
    }

    private static int itemTier(ItemStack stack) {
        if (stack.isEmpty()) return STAGE_EARLY;
        if (stack.is(Items.NETHERITE_HELMET) || stack.is(Items.NETHERITE_CHESTPLATE)
                || stack.is(Items.NETHERITE_LEGGINGS) || stack.is(Items.NETHERITE_BOOTS)
                || stack.is(Items.NETHERITE_SWORD) || stack.is(Items.NETHERITE_PICKAXE)
                || stack.is(Items.NETHERITE_AXE) || stack.is(Items.NETHERITE_SHOVEL)
                || stack.is(Items.NETHERITE_HOE)) {
            return STAGE_LATE;
        }
        if (stack.is(Items.DIAMOND_HELMET) || stack.is(Items.DIAMOND_CHESTPLATE)
                || stack.is(Items.DIAMOND_LEGGINGS) || stack.is(Items.DIAMOND_BOOTS)
                || stack.is(Items.DIAMOND_SWORD) || stack.is(Items.DIAMOND_PICKAXE)
                || stack.is(Items.DIAMOND_AXE) || stack.is(Items.DIAMOND_SHOVEL)
                || stack.is(Items.DIAMOND_HOE)) {
            return STAGE_MID;
        }
        return STAGE_EARLY;
    }
}
