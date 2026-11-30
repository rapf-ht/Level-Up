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
@Table(name = "guild")
@Getter
@Setter
@NoArgsConstructor
public class Guild {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_guild")
    private Long idGuild;

    @Column(name = "name", nullable = false, unique = true, length = 40)
    private String name;

    @Column(name = "description", length = 200)
    private String description;

    // Cor do estandarte: purple, green, gold, blue, red ou orange
    @Column(name = "tone", nullable = false, length = 20)
    private String tone = "purple";

    // Aberta: qualquer um entra. Fechada: o líder aprova os pedidos.
    @Column(name = "is_open", nullable = false)
    private Boolean open = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_leader", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account leader;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
