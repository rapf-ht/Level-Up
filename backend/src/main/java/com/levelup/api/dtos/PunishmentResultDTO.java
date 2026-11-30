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
        // Quantas diárias esquecidas os escudos seguraram
        int shieldsUsed,
        AccountDTO account
) {
}
