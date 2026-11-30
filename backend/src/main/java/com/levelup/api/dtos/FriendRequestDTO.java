package com.levelup.api.dtos;

import java.time.LocalDateTime;

public record FriendRequestDTO(Long idFriendship, PlayerSummaryDTO player, LocalDateTime createdAt) {
}
