package com.levelup.api.dtos;

import java.util.List;

public record PunishmentResultDTO(
        int failedQuestsCount,
        List<Long> failedQuestIds,
        int damageTaken,
        boolean died,
        boolean levelLost,
        int newLevel,
        int xpLost,
        int gcLost,
        AccountDTO account
) {
}
