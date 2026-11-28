package com.levelup.api.dtos;

import com.levelup.api.enums.ConsumableEffectType;

public record UseItemResultDTO(
        Long idInventory,
        Long idItem,
        String itemName,
        ConsumableEffectType effectType,
        int hpRestored,
        int xpGained,
        boolean leveledUp,
        int levelsGained,
        int levelUpGoldBonus,
        int remainingQuantity,
        AccountDTO account
) {
}
