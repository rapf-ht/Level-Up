package com.levelup.api.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGuildDTO(
        @NotBlank(message = "Dê um nome para a guilda.")
        @Size(min = 3, max = 40, message = "O nome da guilda precisa ter de 3 a 40 caracteres.")
        String name,
        @Size(max = 200, message = "A descrição pode ter até 200 caracteres.")
        String description,
        String tone,
        Boolean open
) {
}
