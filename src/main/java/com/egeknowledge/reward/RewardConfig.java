package com.egeknowledge.reward;

import java.util.ArrayList;
import java.util.List;

/**
 * Reward configuration (loaded from {@code config/egeknowledge/rewards.json},
 * auto-generated with sensible defaults on first run). Tiers scale from early
 * to late game; the manager picks one tier and then one weighted bundle from
 * it. Users can edit the JSON to change the economy without touching code.
 */
public final class RewardConfig {

    public XpBonus xpBonus = new XpBonus();
    public List<Tier> tiers = new ArrayList<>();

    public static final class XpBonus {
        public int easy = 5;
        public int medium = 10;
        public int hard = 15;
    }

    public static final class Tier {
        public int id = 0;
        public String label = "";
        public int minSolved = 0;
        public List<Bundle> bundles = new ArrayList<>();
    }

    public static final class Bundle {
        public int weight = 1;
        public int xp = 0;
        public List<ItemEntry> items = new ArrayList<>();
    }

    public static final class ItemEntry {
        public String item = "minecraft:air";
        public int count = 1;
    }

    public static RewardConfig defaults() {
        RewardConfig c = new RewardConfig();
        c.xpBonus.easy = 5;
        c.xpBonus.medium = 10;
        c.xpBonus.hard = 15;

        Tier early = new Tier();
        early.id = 0;
        early.label = "Ранняя игра";
        early.minSolved = 0;
        early.bundles.add(bundle(12, 0, "minecraft:coal", 3));
        early.bundles.add(bundle(12, 0, "minecraft:copper_ingot", 2));
        early.bundles.add(bundle(10, 0, "minecraft:iron_ingot", 2));
        early.bundles.add(bundle(10, 0, "minecraft:bread", 4));
        early.bundles.add(bundle(8, 0, "minecraft:cooked_beef", 3));
        early.bundles.add(bundle(10, 0, "minecraft:arrow", 8));
        early.bundles.add(bundle(6, 0, "minecraft:string", 6));
        early.bundles.add(bundle(6, 0, "minecraft:flint", 4));
        early.bundles.add(bundle(8, 0, "minecraft:torch", 8));
        early.bundles.add(bundle(8, 0, "minecraft:stick", 8));
        c.tiers.add(early);

        Tier mid = new Tier();
        mid.id = 1;
        mid.label = "Средняя игра";
        mid.minSolved = 5;
        mid.bundles.add(bundle(12, 0, "minecraft:iron_ingot", 4));
        mid.bundles.add(bundle(10, 0, "minecraft:gold_ingot", 2));
        mid.bundles.add(bundle(10, 0, "minecraft:redstone", 6));
        mid.bundles.add(bundle(10, 0, "minecraft:lapis_lazuli", 6));
        mid.bundles.add(bundle(8, 0, "minecraft:emerald", 2));
        mid.bundles.add(bundle(10, 0, "minecraft:arrow", 16));
        mid.bundles.add(bundle(8, 0, "minecraft:spectral_arrow", 8));
        mid.bundles.add(bundle(8, 0, "minecraft:golden_apple", 1));
        mid.bundles.add(bundle(8, 0, "minecraft:ender_pearl", 2));
        mid.bundles.add(bundle(8, 0, "minecraft:slime_ball", 4));
        c.tiers.add(mid);

        Tier late = new Tier();
        late.id = 2;
        late.label = "Поздняя игра";
        late.minSolved = 15;
        late.bundles.add(bundle(8, 0, "minecraft:diamond", 1));
        late.bundles.add(bundle(12, 0, "minecraft:emerald", 4));
        late.bundles.add(bundle(10, 0, "minecraft:gold_ingot", 4));
        late.bundles.add(bundle(10, 0, "minecraft:experience_bottle", 4));
        late.bundles.add(bundle(8, 0, "minecraft:ender_pearl", 4));
        late.bundles.add(bundle(8, 0, "minecraft:obsidian", 4));
        late.bundles.add(bundle(8, 0, "minecraft:glowstone_dust", 6));
        late.bundles.add(bundle(8, 0, "minecraft:quartz", 6));
        late.bundles.add(bundle(6, 0, "minecraft:netherite_scrap", 1));
        late.bundles.add(bundle(8, 0, "minecraft:enchanted_book", 1));
        c.tiers.add(late);
        return c;
    }

    private static Bundle bundle(int weight, int xp, String item, int count) {
        Bundle b = new Bundle();
        b.weight = weight;
        b.xp = xp;
        ItemEntry e = new ItemEntry();
        e.item = item;
        e.count = count;
        b.items.add(e);
        return b;
    }

    /** The tier whose id matches, or null. */
    public Tier tierById(int id) {
        for (Tier t : tiers) if (t.id == id) return t;
        return null;
    }
}
