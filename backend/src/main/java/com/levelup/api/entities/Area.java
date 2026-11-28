package com.levelup.api.entities;

import com.levelup.api.enums.AreaColor;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "area")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Area {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_area")
    private Long idArea;

    @Column(name = "slug", nullable = false, length = 50)
    private String slug;

    @Column(name = "label", nullable = false, length = 50)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(name = "color", nullable = false, length = 20)
    private AreaColor color;

    @Column(name = "hint", length = 255)
    private String hint;

    @Column(name = "is_custom", nullable = false)
    private Boolean custom = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_account")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Account account;

    @PrePersist
    protected void onCreate() {
        if (this.custom == null) {
            this.custom = this.account != null;
        }
    }
}
