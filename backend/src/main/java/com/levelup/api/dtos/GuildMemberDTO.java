package com.levelup.api.dtos;

import java.time.LocalDateTime;

public record GuildMemberDTO(PlayerSummaryDTO player, boolean leader, LocalDateTime joinedAt) {
}
