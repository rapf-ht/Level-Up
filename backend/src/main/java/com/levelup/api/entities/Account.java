package com.levelup.api.entities;

import com.levelup.api.enums.ClassPlayer;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;

@Entity
@Table(name = "account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_account")
    private Long idAccount;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "class", nullable = false, length = 20)
    private ClassPlayer classPlayer;

    @Column(name = "level", nullable = false)
    private Integer level = 1;

    @Column(name = "xp_amount", nullable = false)
    private Integer xpAmount = 0;

    @Column(name = "hp_amount", nullable = false)
    private Integer hpAmount = 100;

    @Column(name = "max_hp", nullable = false)
    @ColumnDefault("100")
    private Integer maxHp = 100;

    @Column(name = "gc_amount", nullable = false)
    private Integer gcAmount = 0;

    @Column(name = "last_daily_check")
    private LocalDate lastDailyCheck;

    @Column(name = "is_premium", nullable = false)
    @ColumnDefault("false")
    private Boolean isPremium = false;

    public Account(
            Long idAccount,
            String username,
            String email,
            String password,
            ClassPlayer classPlayer,
            Integer level,
            Integer xpAmount,
            Integer hpAmount,
            Integer gcAmount
    ) {
        this(idAccount, username, email, password, classPlayer, level, xpAmount, hpAmount, 100, gcAmount, null, false);
    }

    // Construtor completo anterior ao Escudo de HP (mantido para quem já o usa)
    public Account(Long idAccount, String username, String email, String password, ClassPlayer classPlayer,
                   Integer level, Integer xpAmount, Integer hpAmount, Integer maxHp, Integer gcAmount,
                   LocalDate lastDailyCheck, Boolean isPremium) {
        this(idAccount, username, email, password, classPlayer, level, xpAmount, hpAmount, maxHp, gcAmount,
                lastDailyCheck, isPremium, null, null, null);
    }

    // Escudo de HP: escudos guardados (nulo = vagas cheias) e semana da última recarga (ver ShieldRules)
    @Column(name = "shield_charges")
    private Integer shieldCharges;

    @Column(name = "shield_recharged_at")
    private LocalDate shieldRechargedAt;

    // Boas-vindas com o pacote inicial de missões: true só em contas novas que ainda não responderam.
    // Contas criadas antes desta coluna ficam com nulo e não veem as boas-vindas.
    @Column(name = "onboarding_pending")
    private Boolean onboardingPending;
}
