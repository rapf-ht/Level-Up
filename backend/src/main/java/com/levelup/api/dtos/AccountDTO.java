package com.levelup.api.dtos;

import com.levelup.api.entities.Account;
import com.levelup.api.enums.ClassPlayer;

public record AccountDTO(
        Long idAccount,
        String username,
        String email,
        ClassPlayer classPlayer,
        Integer level,
        Integer xpAmount,
        Integer hpAmount,
        Integer maxHp,
        Integer gcAmount,
        Boolean isPremium,
        Integer shieldCharges,
        Integer shieldCapacity,
        Boolean onboardingPending
) {
    // Construtor anterior ao Escudo de HP para todos
    public AccountDTO(Long idAccount, String username, String email, ClassPlayer classPlayer, Integer level,
                      Integer xpAmount, Integer hpAmount, Integer maxHp, Integer gcAmount, Boolean isPremium) {
        this(idAccount, username, email, classPlayer, level, xpAmount, hpAmount, maxHp, gcAmount, isPremium, null, null, false);
    }

    public static AccountDTO fromEntity(Account account) {
        return new AccountDTO(
                account.getIdAccount(),
                account.getUsername(),
                account.getEmail(),
                account.getClassPlayer(),
                account.getLevel(),
                account.getXpAmount(),
                account.getHpAmount(),
                account.getMaxHp() != null ? account.getMaxHp() : 100,
                account.getGcAmount(),
                Boolean.TRUE.equals(account.getIsPremium()),
                com.levelup.api.service.ShieldRules.current(account, java.time.LocalDate.now()),
                com.levelup.api.service.ShieldRules.capacity(account),
                Boolean.TRUE.equals(account.getOnboardingPending())
        );
    }
}
