package com.levelup.api.dtos;

import com.levelup.api.enums.GuildPostKind;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateGuildPostDTO(
        @NotNull(message = "Escolha o tipo de publicação.")
        GuildPostKind kind,
        @NotBlank(message = "Dê um nome para a missão.")
        @Size(max = 100, message = "O nome da missão pode ter até 100 caracteres.")
        String title,
        MissionType missionType,
        @NotNull(message = "Escolha a dificuldade.")
        QuestDifficulty difficulty,
        String areaSlug,
        Integer goal,
        LocalDate deadline
) {
}
