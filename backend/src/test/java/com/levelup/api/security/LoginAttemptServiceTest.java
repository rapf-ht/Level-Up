package com.levelup.api.security;

import com.levelup.api.exceptions.TooManyAttemptsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTest {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-07T12:00:00Z"));
    private final Clock clock = new Clock() {
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now.get(); }
    };
    private final LoginAttemptService service = new LoginAttemptService(clock);

    @Test
    void blocksAfterTooManyFailuresAndReleasesAfterTheLock() {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES - 1; i++) service.recordFailure("a@b.com");
        assertThatCode(() -> service.checkAllowed("a@b.com")).doesNotThrowAnyException();

        service.recordFailure("a@b.com");
        assertThatThrownBy(() -> service.checkAllowed("a@b.com")).isInstanceOf(TooManyAttemptsException.class);
        assertThatCode(() -> service.checkAllowed("outra@b.com")).doesNotThrowAnyException();

        now.set(now.get().plus(LoginAttemptService.LOCK_DURATION).plus(Duration.ofSeconds(1)));
        assertThatCode(() -> service.checkAllowed("a@b.com")).doesNotThrowAnyException();
    }

    @Test
    void successResetsTheCount() {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES - 1; i++) service.recordFailure("a@b.com");
        service.recordSuccess("a@b.com");
        service.recordFailure("a@b.com");
        assertThatCode(() -> service.checkAllowed("a@b.com")).doesNotThrowAnyException();
    }
}
