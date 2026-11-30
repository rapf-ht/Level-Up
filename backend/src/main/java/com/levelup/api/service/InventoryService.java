package com.levelup.api.service;

import com.levelup.api.dtos.AccountDTO;
import com.levelup.api.dtos.InventoryItemDTO;
import com.levelup.api.dtos.PurchaseResultDTO;
import com.levelup.api.dtos.SaleResultDTO;
import com.levelup.api.dtos.UseItemResultDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Inventory;
import com.levelup.api.entities.Item;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final AccountRepository accountRepository;
    private final ItemService itemService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<InventoryItemDTO> listInventory(
            Long accountId,
            ItemType type,
            EquipmentSlot slot,
            Boolean equipped
    ) {
        List<Inventory> items;
        if (type != null) {
            items = inventoryRepository.findByAccountIdAndItemTypeWithItem(accountId, type);
        } else if (slot != null) {
            items = inventoryRepository.findByAccountIdAndSlotWithItem(accountId, slot);
        } else {
            items = inventoryRepository.findAllByAccountIdWithItem(accountId);
        }

        return items.stream()
                .filter(inv -> slot == null || inv.getItem().getSlot() == slot)
                .filter(inv -> equipped == null || Boolean.TRUE.equals(inv.getEquipped()) == equipped)
                .map(InventoryItemDTO::fromEntity)
                .toList();
    }

    @Transactional
    public PurchaseResultDTO buyItem(Long accountId, Long itemId) {
        Account account = findAccountForUpdate(accountId);
        Item item = itemService.findItemOrThrow(itemId);

        Optional<Inventory> existing = inventoryRepository
                .findByAccount_IdAccountAndItem_IdItem(accountId, item.getIdItem());
        if (existing.isPresent() && !item.isConsumable()) {
            throw new ConflictException("Você já possui este item.");
        }

        if (item.isPremiumOnly() && !Boolean.TRUE.equals(account.getIsPremium())) {
            throw new BusinessException("Este item é exclusivo para Patronos.");
        }

        int currentGold = safeInt(account.getGcAmount(), 0);
        int price = safeInt(item.getGcPrice(), 0);
        if (currentGold < price) {
            int missing = price - currentGold;
            throw new BusinessException("Ouro insuficiente. Faltam " + missing + " GC.");
        }

        account.setGcAmount(currentGold - price);

        Inventory inventory;
        if (existing.isPresent()) {
            inventory = existing.get();
            inventory.setQuantity(Math.max(1, safeInt(inventory.getQuantity(), 1)) + 1);
        } else {
            inventory = new Inventory();
            inventory.setAccount(account);
            inventory.setItem(item);
            inventory.setQuantity(1);
            inventory.setEquipped(false);
            inventory.setAcquiredAt(LocalDateTime.now(clock));
        }

        Inventory savedInventory = inventoryRepository.save(inventory);
        Account savedAccount = accountRepository.save(account);

        return new PurchaseResultDTO(
                InventoryItemDTO.fromEntity(savedInventory),
                price,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    @Transactional
    public SaleResultDTO sellItem(Long accountId, Long inventoryId) {
        Account account = findAccountForUpdate(accountId);
        Inventory inventory = findOwnedInventoryOrThrow(accountId, inventoryId);

        Item item = inventory.getItem();
        int sellPrice = item.getSellPrice();
        int currentQty = Math.max(1, safeInt(inventory.getQuantity(), 1));
        int currentGold = safeInt(account.getGcAmount(), 0);

        account.setGcAmount(currentGold + sellPrice);

        int remainingQuantity;
        boolean wasEquipped;
        if (currentQty > 1) {
            remainingQuantity = currentQty - 1;
            wasEquipped = false;
            inventory.setQuantity(remainingQuantity);
            inventoryRepository.save(inventory);
        } else {
            remainingQuantity = 0;
            wasEquipped = Boolean.TRUE.equals(inventory.getEquipped());
            inventoryRepository.delete(inventory);
        }

        Account savedAccount = accountRepository.save(account);

        return new SaleResultDTO(
                inventoryId,
                item.getIdItem(),
                item.getName(),
                sellPrice,
                remainingQuantity,
                wasEquipped,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    @Transactional
    public InventoryItemDTO equip(Long accountId, Long inventoryId) {
        findAccountForUpdate(accountId);
        Inventory target = findOwnedInventoryOrThrow(accountId, inventoryId);

        EquipmentSlot slot = target.getItem().getSlot();
        if (target.getItem().isConsumable() || slot == null) {
            throw new BusinessException("Itens consumíveis não podem ser equipados.");
        }

        if (Boolean.TRUE.equals(target.getEquipped())) {
            return InventoryItemDTO.fromEntity(target);
        }

        List<Inventory> equippedSameSlot = inventoryRepository.findEquippedByAccountIdAndSlot(accountId, slot);
        List<Inventory> toUnequip = equippedSameSlot.stream()
                .filter(inv -> !inv.getIdInventory().equals(target.getIdInventory()))
                .peek(inv -> inv.setEquipped(false))
                .toList();

        if (!toUnequip.isEmpty()) {
            inventoryRepository.saveAll(toUnequip);
        }

        target.setEquipped(true);
        return InventoryItemDTO.fromEntity(inventoryRepository.save(target));
    }

    @Transactional
    public InventoryItemDTO unequip(Long accountId, Long inventoryId) {
        findAccountForUpdate(accountId);
        Inventory target = findOwnedInventoryOrThrow(accountId, inventoryId);

        target.setEquipped(false);
        return InventoryItemDTO.fromEntity(inventoryRepository.save(target));
    }

    @Transactional
    public UseItemResultDTO useItem(Long accountId, Long inventoryId) {
        Account account = findAccountForUpdate(accountId);
        Inventory inventory = findOwnedInventoryOrThrow(accountId, inventoryId);
        Item item = inventory.getItem();

        if (!item.isConsumable() || item.getEffectType() == null
                || item.getEffectValue() == null || item.getEffectValue() <= 0) {
            throw new BusinessException("Apenas itens consumíveis podem ser usados.");
        }

        int maxHp = Math.max(1, safeInt(account.getMaxHp(), AccomplishService.MAX_HP));
        int hpRestored = 0;
        int xpGained = 0;
        int levelsGained = 0;
        int levelUpGoldBonus = 0;

        ConsumableEffectType effectType = item.getEffectType();
        int effectValue = item.getEffectValue();

        if (effectType == ConsumableEffectType.HEAL_HP) {
            int currentHp = safeInt(account.getHpAmount(), maxHp);
            if (currentHp >= maxHp) {
                throw new BusinessException("Seu HP já está cheio.");
            }
            int newHp = Math.min(maxHp, currentHp + effectValue);
            hpRestored = newHp - currentHp;
            account.setHpAmount(newHp);
        } else if (effectType == ConsumableEffectType.GRANT_XP) {
            xpGained = effectValue;
            account.setXpAmount(safeInt(account.getXpAmount(), 0) + xpGained);
            account.setLevel(Math.max(1, safeInt(account.getLevel(), 1)));

            while (account.getXpAmount() >= account.getLevel() * AccomplishService.LEVEL_UP_XP_MULTIPLIER) {
                int xpNeeded = account.getLevel() * AccomplishService.LEVEL_UP_XP_MULTIPLIER;
                account.setXpAmount(account.getXpAmount() - xpNeeded);
                account.setLevel(account.getLevel() + 1);
                account.setHpAmount(maxHp);
                account.setGcAmount(safeInt(account.getGcAmount(), 0) + AccomplishService.LEVEL_UP_GOLD_BONUS);
                levelsGained++;
                levelUpGoldBonus += AccomplishService.LEVEL_UP_GOLD_BONUS;
            }
        }

        int currentQty = Math.max(1, safeInt(inventory.getQuantity(), 1));
        int remainingQuantity;
        if (currentQty > 1) {
            remainingQuantity = currentQty - 1;
            inventory.setQuantity(remainingQuantity);
            inventoryRepository.save(inventory);
        } else {
            remainingQuantity = 0;
            inventoryRepository.delete(inventory);
        }

        Account savedAccount = accountRepository.save(account);

        return new UseItemResultDTO(
                inventoryId,
                item.getIdItem(),
                item.getName(),
                effectType,
                hpRestored,
                xpGained,
                levelsGained > 0,
                levelsGained,
                levelUpGoldBonus,
                remainingQuantity,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    private Account findAccountForUpdate(Long accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
    }

    private Inventory findOwnedInventoryOrThrow(Long accountId, Long inventoryId) {
        return inventoryRepository.findByIdAndAccountIdWithItem(inventoryId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado no seu inventário."));
    }

    private int safeInt(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }
}
