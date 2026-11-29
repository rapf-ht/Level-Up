package com.levelup.api.dtos;

import com.levelup.api.entities.Inventory;

import java.time.LocalDateTime;

public record InventoryItemDTO(
        Long idInventory,
        ItemDTO item,
        Integer quantity,
        Boolean equipped,
        LocalDateTime acquiredAt
) {
    public static InventoryItemDTO fromEntity(Inventory inventory) {
        int qty = inventory.getQuantity() != null ? inventory.getQuantity() : 1;
        return new InventoryItemDTO(
                inventory.getIdInventory(),
                ItemDTO.fromEntity(inventory.getItem()),
                qty,
                inventory.getEquipped(),
                inventory.getAcquiredAt()
        );
    }
}
