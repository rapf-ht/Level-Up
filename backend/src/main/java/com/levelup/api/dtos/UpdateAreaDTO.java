package com.levelup.api.dtos;

import com.levelup.api.enums.AreaColor;
import jakarta.validation.constraints.Size;

public record UpdateAreaDTO(
        @Size(min = 2, max = 24, message = "Nome da área deve ter entre 2 e 24 caracteres.")
        String label,

        AreaColor color,

        @Size(max = 255, message = "Descrição da área deve ter no máximo 255 caracteres.")
        String hint
) {
}
