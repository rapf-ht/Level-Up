package com.levelup.api.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordDTO(
        @NotBlank(message = "Link de redefinição inválido.")
        String token,

        // Mesmas regras do cadastro (SignupDTO)
        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 8, max = 100, message = "A senha deve ter no mínimo 8 caracteres.")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z]).+$", message = "A senha deve conter letras maiúsculas e minúsculas.")
        String password
) {
}
