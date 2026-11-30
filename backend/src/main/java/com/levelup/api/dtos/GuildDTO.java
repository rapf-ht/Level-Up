package com.levelup.api.dtos;

public record GuildDTO(
        Long idGuild,
        String name,
        String description,
        String tone,
        boolean open,
        Long leaderId,
        String leader,
        long members,
        int capacity,
        // LEADER, MEMBER, REQUESTED, INVITED ou NONE
        String myStatus
) {
}
