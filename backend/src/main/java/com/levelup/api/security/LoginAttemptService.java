package com.levelup.api.security;

import com.levelup.api.exceptions.TooManyAttemptsException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freia quem tenta adivinhar senhas: depois de MAX_FAILURES erros seguidos no mesmo e-mail,
 * o login desse e-mail fica bloqueado por LOCK_DURATION. Um acerto zera a contagem.
 * Fica na memória do servidor (some ao reiniciar), o que basta para uma única instância.
 */
@Service
public class LoginAttemptService {

    public static final int MAX_FAILURES = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    private record Attempts(int failures, Instant lockedUntil) {}

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public void checkAllowed(String email) {
        Attempts current = attempts.get(email);
        if (current == null || current.lockedUntil() == null) return;
        Instant now = clock.instant();
        if (now.isBefore(current.lockedUntil())) {
            long minutes = Math.max(1, Duration.between(now, current.lockedUntil()).toSeconds() / 60 + 1);
            throw new TooManyAttemptsException("Muitas tentativas de entrar com senha errada. Tente de novo em "
                    + minutes + (minutes == 1 ? " minuto." : " minutos."));
        }
        attempts.remove(email);
    }

    public void recordFailure(String email) {
        attempts.compute(email, (key, current) -> {
            int failures = (current == null ? 0 : current.failures()) + 1;
            Instant lockedUntil = failures >= MAX_FAILURES ? clock.instant().plus(LOCK_DURATION) : null;
            return new Attempts(failures, lockedUntil);
        });
    }

    public void recordSuccess(String email) {
        attempts.remove(email);
    }
}
