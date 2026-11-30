package com.levelup.api.dtos;

import java.time.LocalDateTime;

public record GuildRequestDTO(
        Long idGuildRequest,
        Long guildId,
        String guildName,
        String guildLeader,
        // REQUEST (pedido para entrar) ou INVITE (convite do líder)
        String type,
        PlayerSummaryDTO player,
        LocalDateTime createdAt
) {
}
