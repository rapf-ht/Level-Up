package com.levelup.api.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.levelup.api.enums.Achievement;

@Entity
@Table(name = "account_achievement", uniqueConstraints = @UniqueConstraint(columnNames = {"id_account", "code"}))
@Getter
@Setter
@NoArgsConstructor
public class AccountAchievement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_account_achievement")
    private Long idAccountAchievement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_account", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 30)
    private Achievement achievement;

    @Column(name = "unlocked_at", nullable = false)
    private LocalDateTime unlockedAt;

    public AccountAchievement(Account account, Achievement achievement, LocalDateTime unlockedAt) {
        this.account = account;
        this.achievement = achievement;
        this.unlockedAt = unlockedAt;
    }
}
