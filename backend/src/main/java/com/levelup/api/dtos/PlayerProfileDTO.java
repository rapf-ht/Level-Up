package com.levelup.api.dtos;

import java.util.List;

public record PlayerProfileDTO(
        PlayerSummaryDTO player,
        int rank,
        int completed,
        int recordStreak,
        List<String> guilds,
        List<String> achievements,
        String friendship,
        Long friendshipId
) {
}
