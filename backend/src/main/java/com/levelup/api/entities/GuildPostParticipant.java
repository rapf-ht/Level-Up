package com.levelup.api.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Quem adotou a missão do mural (SHARED) ou entrou na missão em grupo (GROUP), com a missão criada na conta
@Entity
@Table(name = "guild_post_participant", uniqueConstraints = @UniqueConstraint(columnNames = {"id_guild_post", "id_account"}))
@Getter
@Setter
@NoArgsConstructor
public class GuildPostParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_participant")
    private Long idParticipant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_guild_post", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private GuildPost post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_account", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account account;

    // Missão criada na conta do participante (pode ser apagada por ele depois)
    @Column(name = "id_quest")
    private Long questId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public GuildPostParticipant(GuildPost post, Account account, Long questId, LocalDateTime createdAt) {
        this.post = post;
        this.account = account;
        this.questId = questId;
        this.createdAt = createdAt;
    }
}
