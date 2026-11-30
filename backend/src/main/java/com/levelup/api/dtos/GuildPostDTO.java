package com.levelup.api.dtos;

import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record GuildPostDTO(
        Long idGuildPost,
        Long guildId,
        String guildName,
        // SHARED (para adotar) ou GROUP (missão em grupo)
        String kind,
        String title,
        MissionType missionType,
        QuestDifficulty difficulty,
        String areaSlug,
        String author,
        Integer goal,
        LocalDate deadline,
        int progress,
        long participants,
        boolean joined,
        boolean registeredToday,
        boolean bonusPaid,
        // OPEN, DONE (meta batida) ou EXPIRED (prazo acabou sem a meta)
        String status,
        boolean canDelete,
        LocalDateTime createdAt
) {
}
