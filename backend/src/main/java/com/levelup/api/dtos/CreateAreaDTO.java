package com.levelup.api.dtos;

import com.levelup.api.enums.AreaColor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAreaDTO(
        @NotBlank(message = "Nome da área é obrigatório.")
        @Size(min = 2, max = 24, message = "Nome da área deve ter entre 2 e 24 caracteres.")
        String label,

        @NotNull(message = "Cor da área é obrigatória.")
        AreaColor color,

        @Size(max = 255, message = "Descrição da área deve ter no máximo 255 caracteres.")
        String hint
) {
}
