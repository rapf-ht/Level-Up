package com.levelup.api.service;

import com.levelup.api.entities.Account;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/*
 * Escudo de HP: cada escudo segura uma diária esquecida (não tira HP).
 * Plano básico: 2 vagas e 1 escudo novo por semana. Patrono: 3 vagas e 2 escudos novos por semana.
 * A recarga acontece no início de cada semana (domingo) e nunca passa do número de vagas.
 * Contas novas começam com as vagas cheias.
 */
public final class ShieldRules {

    public static final int CAPACITY_BASIC = 2;
    public static final int CAPACITY_PATRON = 3;
    public static final int RECHARGE_BASIC = 1;
    public static final int RECHARGE_PATRON = 2;

    private ShieldRules() {
    }

    public static int capacity(Account account) {
        return Boolean.TRUE.equals(account.getIsPremium()) ? CAPACITY_PATRON : CAPACITY_BASIC;
    }

    public static int weeklyRecharge(Account account) {
        return Boolean.TRUE.equals(account.getIsPremium()) ? RECHARGE_PATRON : RECHARGE_BASIC;
    }

    public static LocalDate weekStart(LocalDate day) {
        return day.minusDays(day.getDayOfWeek().getValue() % 7);
    }

    // Escudos disponíveis hoje, já com as recargas das semanas que passaram (sem alterar a conta)
    public static int current(Account account, LocalDate today) {
        int capacity = capacity(account);
        Integer charges = account.getShieldCharges();
        if (charges == null) {
            return capacity;
        }
        LocalDate last = account.getShieldRechargedAt();
        LocalDate thisWeek = weekStart(today);
        long total = charges;
        if (last == null) {
            total += weeklyRecharge(account);
        } else if (last.isBefore(thisWeek)) {
            long weeks = ChronoUnit.WEEKS.between(weekStart(last), thisWeek);
            total += weeks * weeklyRecharge(account);
        }
        return (int) Math.max(0, Math.min(capacity, total));
    }

    // Aplica as recargas na conta
    public static void refresh(Account account, LocalDate today) {
        account.setShieldCharges(current(account, today));
        account.setShieldRechargedAt(weekStart(today));
    }
}
