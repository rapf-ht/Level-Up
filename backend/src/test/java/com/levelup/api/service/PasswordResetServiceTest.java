package com.levelup.api.service;

import com.levelup.api.entities.Account;
import com.levelup.api.entities.PasswordResetToken;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.PasswordResetTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(accountRepository, tokenRepository, passwordEncoder, clock, "http://localhost:5173/");
    }

    private Account account() {
        Account account = new Account();
        account.setIdAccount(1L);
        account.setEmail("heroi@levelup.com");
        account.setPassword(passwordEncoder.encode("SenhaAntiga1"));
        return account;
    }

    @Test
    void shouldCreateOneHourLinkForExistingEmail() {
        when(accountRepository.findByEmailIgnoreCase("heroi@levelup.com")).thenReturn(Optional.of(account()));

        String link = service.requestReset("  Heroi@LevelUp.com ");

        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(saved.capture());
        assertThat(link).startsWith("http://localhost:5173/redefinir-senha?token=").endsWith(saved.getValue().getToken());
        assertThat(saved.getValue().getToken()).hasSize(64);
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(LocalDateTime.now(clock).plusMinutes(60));
    }

    @Test
    void shouldStaySilentForUnknownEmail() {
        when(accountRepository.findByEmailIgnoreCase("ninguem@levelup.com")).thenReturn(Optional.empty());

        assertThat(service.requestReset("ninguem@levelup.com")).isNull();
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void shouldResetPasswordAndMarkLinkAsUsed() {
        Account account = account();
        PasswordResetToken token = new PasswordResetToken();
        token.setToken("abc");
        token.setAccount(account);
        token.setExpiresAt(LocalDateTime.now(clock).plusMinutes(30));
        when(tokenRepository.findByToken("abc")).thenReturn(Optional.of(token));

        service.resetPassword("abc", "SenhaNova123");

        assertThat(passwordEncoder.matches("SenhaNova123", account.getPassword())).isTrue();
        assertThat(token.getUsedAt()).isEqualTo(LocalDateTime.now(clock));
    }

    @Test
    void shouldRejectExpiredOrUsedLinks() {
        PasswordResetToken expired = new PasswordResetToken();
        expired.setAccount(account());
        expired.setExpiresAt(LocalDateTime.now(clock).minusMinutes(1));
        PasswordResetToken used = new PasswordResetToken();
        used.setAccount(account());
        used.setExpiresAt(LocalDateTime.now(clock).plusMinutes(30));
        used.setUsedAt(LocalDateTime.now(clock).minusMinutes(5));
        when(tokenRepository.findByToken("velho")).thenReturn(Optional.of(expired));
        when(tokenRepository.findByToken("usado")).thenReturn(Optional.of(used));
        when(tokenRepository.findByToken("nao-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("velho", "SenhaNova123")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.resetPassword("usado", "SenhaNova123")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.resetPassword("nao-existe", "SenhaNova123")).isInstanceOf(BusinessException.class);
        verify(accountRepository, never()).save(any());
    }
}
