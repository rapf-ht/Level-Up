package com.levelup.api.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "guild_member", uniqueConstraints = @UniqueConstraint(columnNames = {"id_guild", "id_account"}))
@Getter
@Setter
@NoArgsConstructor
public class GuildMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_guild_member")
    private Long idGuildMember;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_guild", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Guild guild;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_account", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account account;

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    public GuildMember(Guild guild, Account account, LocalDateTime joinedAt) {
        this.guild = guild;
        this.account = account;
        this.joinedAt = joinedAt;
    }
}
