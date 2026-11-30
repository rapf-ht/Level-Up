package com.levelup.api.dtos;

public record GroupRegistrationDTO(
        QuestCompletionDTO completion,
        GuildPostDTO post,
        boolean goalReached,
        int bonusXp,
        int bonusGold,
        AccountDTO account
) {
}
