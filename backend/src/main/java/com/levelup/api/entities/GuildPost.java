package com.levelup.api.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.levelup.api.enums.GuildPostKind;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;

// Publicação no mural da guilda
@Entity
@Table(name = "guild_post")
@Getter
@Setter
@NoArgsConstructor
public class GuildPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_guild_post")
    private Long idGuildPost;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_guild", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Guild guild;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_author", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account author;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 20)
    private GuildPostKind kind;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "mission_type", nullable = false, length = 20)
    private MissionType missionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 20)
    private QuestDifficulty difficulty;

    @Column(name = "area_slug", length = 60)
    private String areaSlug;

    // Só nas missões em grupo
    @Column(name = "goal")
    private Integer goal;

    @Column(name = "deadline")
    private LocalDate deadline;

    @Column(name = "bonus_paid", nullable = false)
    private Boolean bonusPaid = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
