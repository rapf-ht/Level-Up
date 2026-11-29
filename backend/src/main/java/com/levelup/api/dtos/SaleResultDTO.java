package com.levelup.api.dtos;

public record SaleResultDTO(
        Long idInventory,
        Long idItem,
        String itemName,
        int gcEarned,
        int remainingQuantity,
        boolean wasEquipped,
        AccountDTO account
) {
}
