package com.levelup.api.dtos;

import com.levelup.api.entities.Item;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;

public record ItemDTO(
        Long idItem,
        String slug,
        String name,
        String description,
        String icon,
        String sprite,
        Integer gcPrice,
        Integer sellPrice,
        ItemType type,
        EquipmentSlot slot,
        ConsumableEffectType effectType,
        Integer effectValue,
        boolean consumable,
        boolean premiumOnly,
        Long idQuest
) {
    public static ItemDTO fromEntity(Item item) {
        return new ItemDTO(
                item.getIdItem(),
                item.getSlug(),
                item.getName(),
                item.getDescription(),
                item.getIcon(),
                item.getSprite(),
                item.getGcPrice(),
                item.getSellPrice(),
                item.getItemType(),
                item.getSlot(),
                item.getEffectType(),
                item.getEffectValue(),
                item.isConsumable(),
                item.isPremiumOnly(),
                item.getQuest() != null ? item.getQuest().getIdQuest() : null
        );
    }
}
