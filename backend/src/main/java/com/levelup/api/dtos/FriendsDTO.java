package com.levelup.api.dtos;

import java.util.List;

public record FriendsDTO(List<PlayerSummaryDTO> friends, List<FriendRequestDTO> received, List<FriendRequestDTO> sent) {
}
