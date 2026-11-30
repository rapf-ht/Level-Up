package com.levelup.api.entities;

import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "quest")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Quest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_quest")
    private Long idQuest;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "xp_reward", nullable = false)
    private Integer xpReward = 0;

    @Column(name = "gc_amount", nullable = false)
    private Integer gcAmount = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 20)
    private QuestDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "mission_type", nullable = false, length = 20)
    @ColumnDefault("'AFAZER'")
    private MissionType missionType = MissionType.AFAZER;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_area", nullable = false)
    private Area area;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_account")
    private Account account;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Missão em grupo do mural da guilda (nulo nas missões comuns)
    @Column(name = "group_post_id")
    private Long groupPostId;

    // Último dia para registrar a missão em grupo
    @Column(name = "group_deadline")
    private LocalDate groupDeadline;

    // Construtor anterior às missões em grupo (mantido para quem já o usa)
    public Quest(Long idQuest, String title, String description, Integer xpReward, Integer gcAmount,
                 QuestDifficulty difficulty, MissionType missionType, LocalDate dueDate, Area area,
                 Account account, LocalDateTime createdAt) {
        this(idQuest, title, description, xpReward, gcAmount, difficulty, missionType, dueDate, area, account,
                createdAt, null, null);
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.missionType == null) {
            this.missionType = MissionType.AFAZER;
        }
    }
}
