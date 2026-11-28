package com.levelup.api.dtos;

import com.levelup.api.entities.Accomplish;
import com.levelup.api.enums.AccomplishStatus;

import java.time.LocalDateTime;

public record AccomplishDTO(
        Long idAccomplish,
        Long idQuest,
        Long idAccount,
        QuestDTO quest,
        AccomplishStatus status,
        Integer xpEarned,
        Integer gcEarned,
        Integer hpLost,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        LocalDateTime failedAt
) {
    public static AccomplishDTO fromEntity(Accomplish accomplish) {
        return new AccomplishDTO(
                accomplish.getIdAccomplish(),
                accomplish.getQuest().getIdQuest(),
                accomplish.getAccount().getIdAccount(),
                QuestDTO.fromEntity(accomplish.getQuest()),
                accomplish.getStatus(),
                accomplish.getXpEarned(),
                accomplish.getGcEarned(),
                accomplish.getHpLost(),
                accomplish.getCreatedAt(),
                accomplish.getCompletedAt(),
                accomplish.getFailedAt()
        );
    }
}
