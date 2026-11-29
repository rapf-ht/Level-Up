package com.levelup.api.dtos;

import com.levelup.api.entities.Quest;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record QuestDTO(
        Long idQuest,
        String title,
        String description,
        Integer xpReward,
        Integer gcAmount,
        QuestDifficulty difficulty,
        MissionType missionType,
        LocalDate dueDate,
        AreaDTO area,
        Long idAccount,
        LocalDateTime createdAt
) {
    public static QuestDTO fromEntity(Quest quest) {
        return new QuestDTO(
                quest.getIdQuest(),
                quest.getTitle(),
                quest.getDescription(),
                quest.getXpReward(),
                quest.getGcAmount(),
                quest.getDifficulty(),
                quest.getMissionType(),
                quest.getDueDate(),
                quest.getArea() != null ? AreaDTO.fromEntity(quest.getArea()) : null,
                quest.getAccount() != null ? quest.getAccount().getIdAccount() : null,
                quest.getCreatedAt()
        );
    }
}
