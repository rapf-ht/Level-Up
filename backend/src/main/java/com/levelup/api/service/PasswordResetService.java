package com.levelup.api.service;

import com.levelup.api.entities.Account;
import com.levelup.api.entities.PasswordResetToken;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.PasswordResetTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * Recuperação de senha em "modo desenvolvimento": em vez de enviar e-mail, o link de redefinição
 * é escrito no log do backend. Para enviar e-mail de verdade, troque o log por um envio (JavaMailSender).
 */
@Slf4j
@Service
public class PasswordResetService {

    public static final int TOKEN_VALIDITY_MINUTES = 60;
    private static final String INVALID_LINK = "Este link de redefinição é inválido ou já expirou. Peça um novo.";

    private final AccountRepository accountRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String frontendUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(
            AccountRepository accountRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl
    ) {
        this.accountRepository = accountRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.frontendUrl = frontendUrl.replaceAll("/$", "");
    }

    /**
     * Cria um link de redefinição para o e-mail, se houver conta. A resposta é sempre a mesma,
     * para não revelar quais e-mails têm conta. Devolve o link (só para testes), ou null.
     */
    @Transactional
    public String requestReset(String email) {
        return accountRepository.findByEmailIgnoreCase(email.trim().toLowerCase())
                .map(this::createLink)
                .orElse(null);
    }

    private String createLink(Account account) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        PasswordResetToken token = new PasswordResetToken();
        token.setToken(HexFormat.of().formatHex(bytes));
        token.setAccount(account);
        token.setExpiresAt(LocalDateTime.now(clock).plusMinutes(TOKEN_VALIDITY_MINUTES));
        tokenRepository.save(token);

        String link = frontendUrl + "/redefinir-senha?token=" + token.getToken();
        log.info("[MODO DEV] Link de redefinição de senha para {} (válido por {} min): {}",
                account.getEmail(), TOKEN_VALIDITY_MINUTES, link);
        return link;
    }

    @Transactional
    public void resetPassword(String tokenValue, String newPassword) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new BusinessException(INVALID_LINK));
        LocalDateTime now = LocalDateTime.now(clock);
        if (token.getUsedAt() != null || !now.isBefore(token.getExpiresAt())) {
            throw new BusinessException(INVALID_LINK);
        }
        Account account = token.getAccount();
        account.setPassword(passwordEncoder.encode(newPassword));
        accountRepository.save(account);
        token.setUsedAt(now);
        tokenRepository.save(token);
    }
}
