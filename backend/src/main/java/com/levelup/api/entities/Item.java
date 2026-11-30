package com.levelup.api.entities;

import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item")
    private Long idItem;

    @Column(name = "slug", nullable = false, unique = true, length = 60)
    private String slug;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "icon", length = 255)
    private String icon;

    @Column(name = "sprite", length = 60)
    private String sprite;

    @Column(name = "gc_price", nullable = false)
    private Integer gcPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private ItemType itemType;

    @Enumerated(EnumType.STRING)
    @Column(name = "slot", length = 20)
    private EquipmentSlot slot;

    @Enumerated(EnumType.STRING)
    @Column(name = "effect_type", length = 20)
    private ConsumableEffectType effectType;

    @Column(name = "effect_value")
    private Integer effectValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_quest")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Quest quest;

    // Item exclusivo do Patrono (Bazar do Patrono). Nulo nos itens antigos = não exclusivo.
    @Column(name = "premium_only")
    private Boolean premiumOnly = false;

    // Construtor usado pelo catálogo e pelos testes (itens comuns, não exclusivos)
    public Item(Long idItem, String slug, String name, String description, String icon, String sprite, Integer gcPrice,
                ItemType itemType, EquipmentSlot slot, ConsumableEffectType effectType, Integer effectValue, Quest quest) {
        this(idItem, slug, name, description, icon, sprite, gcPrice, itemType, slot, effectType, effectValue, quest, false);
    }

    public boolean isPremiumOnly() {
        return Boolean.TRUE.equals(premiumOnly);
    }

    @Transient
    public int getSellPrice() {
        return gcPrice == null ? 0 : gcPrice / 2;
    }

    @Transient
    public boolean isConsumable() {
        return itemType == ItemType.CONSUMIVEL;
    }
}
