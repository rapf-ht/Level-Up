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
        LocalDateTime createdAt,
        Long groupPostId,
        LocalDate groupDeadline
) {
    // Construtor anterior às missões em grupo
    public QuestDTO(Long idQuest, String title, String description, Integer xpReward, Integer gcAmount,
                    QuestDifficulty difficulty, MissionType missionType, LocalDate dueDate, AreaDTO area,
                    Long idAccount, LocalDateTime createdAt) {
        this(idQuest, title, description, xpReward, gcAmount, difficulty, missionType, dueDate, area, idAccount,
                createdAt, null, null);
    }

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
                quest.getCreatedAt(),
                quest.getGroupPostId(),
                quest.getGroupDeadline()
        );
    }
}
