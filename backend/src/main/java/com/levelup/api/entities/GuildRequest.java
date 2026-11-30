package com.levelup.api.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.levelup.api.enums.GuildRequestType;

@Entity
@Table(name = "guild_request", uniqueConstraints = @UniqueConstraint(columnNames = {"id_guild", "id_account"}))
@Getter
@Setter
@NoArgsConstructor
public class GuildRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_guild_request")
    private Long idGuildRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_guild", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Guild guild;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_account", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private GuildRequestType type;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public GuildRequest(Guild guild, Account account, GuildRequestType type, LocalDateTime createdAt) {
        this.guild = guild;
        this.account = account;
        this.type = type;
        this.createdAt = createdAt;
    }
}
