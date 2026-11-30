package com.levelup.api.dtos;

import com.levelup.api.enums.ClassPlayer;

import java.util.Map;

// Jogador como aparece na Taverna (ranking, amigos, membros de guilda)
public record PlayerSummaryDTO(
        Long idAccount,
        String username,
        ClassPlayer classPlayer,
        Integer level,
        int weeklyXp,
        int streak,
        Map<String, String> equipped,
        boolean me,
        boolean friend
) {
}
