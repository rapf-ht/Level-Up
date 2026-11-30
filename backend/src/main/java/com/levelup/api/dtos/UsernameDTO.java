package com.levelup.api.dtos;

import jakarta.validation.constraints.NotBlank;

public record UsernameDTO(@NotBlank(message = "Informe o nome do jogador.") String username) {
}
