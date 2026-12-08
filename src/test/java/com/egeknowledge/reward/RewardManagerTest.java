package com.egeknowledge.reward;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RewardManagerTest {

    @Test
    void easyTasksNeverReachLateTier() {
        assertEquals(0, RewardManager.pickTier(100, 2, "easy"));
    }

    @Test
    void hardTasksAllowLateTierForAdvancedPlayers() {
        assertEquals(2, RewardManager.pickTier(20, 2, "hard"));
    }

    @Test
    void earlyPlayerStaysLowEvenOnHardTasks() {
        assertEquals(0, RewardManager.pickTier(0, 0, "hard"));
    }

    @Test
    void midDifficultyCapsAtTierOne() {
        assertEquals(1, RewardManager.pickTier(20, 2, "medium"));
    }

    @Test
    void solvedCountRaisesTier() {
        assertEquals(1, RewardManager.pickTier(10, 0, "hard"));
        assertEquals(2, RewardManager.pickTier(20, 0, "hard"));
    }
}
