package com.levelup.api.controllers;

import com.levelup.api.dtos.ForgotPasswordDTO;
import com.levelup.api.dtos.ResetPasswordDTO;
import com.levelup.api.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Recuperação de senha (rotas públicas). */
@RestController
@RequestMapping("/api/account/password")
@RequiredArgsConstructor
public class PasswordController {

    private final PasswordResetService passwordResetService;

    // Sempre 204, exista ou não uma conta com o e-mail (não revela quem tem conta)
    @PostMapping("/forgot")
    public ResponseEntity<Void> forgot(@Valid @RequestBody ForgotPasswordDTO dto) {
        passwordResetService.requestReset(dto.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset")
    public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordDTO dto) {
        passwordResetService.resetPassword(dto.token(), dto.password());
        return ResponseEntity.noContent().build();
    }
}
