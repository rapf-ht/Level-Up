package com.levelup.api.dtos;

import java.util.List;

public record GuildDetailDTO(
        GuildDTO guild,
        List<GuildMemberDTO> members,
        List<GuildRequestDTO> requests,
        List<GuildRequestDTO> invites,
        List<GuildPostDTO> posts
) {
}
