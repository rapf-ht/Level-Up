package com.levelup.api.service;

import com.levelup.api.dtos.InventoryItemDTO;
import com.levelup.api.dtos.PurchaseResultDTO;
import com.levelup.api.dtos.SaleResultDTO;
import com.levelup.api.dtos.UseItemResultDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Inventory;
import com.levelup.api.entities.Item;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.InventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-11-25T13:00:00Z"),
            SAO_PAULO
    );

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ItemService itemService;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(inventoryRepository, accountRepository, itemService, FIXED_CLOCK);
    }

    private Account account(Long id, int gc) {
        return new Account(id, "Heroi" + id, "h" + id + "@levelup.com", "hash", ClassPlayer.GUERREIRO, 1, 0, 100, gc);
    }

    private Item equippable(Long id, String slug, String name, int price, ItemType type, EquipmentSlot slot) {
        return new Item(id, slug, name, "Descrição " + name, null, null, price, type, slot, null, null, null);
    }

    private Item consumable(Long id, String slug, String name, int price, ConsumableEffectType effectType, int effectValue) {
        return new Item(id, slug, name, "Descrição " + name, "/ui/" + slug + ".png", null, price, ItemType.CONSUMIVEL, null, effectType, effectValue, null);
    }

    @Test
    void shouldBuyUniqueItemWithQuantityOneAndDeductGold() {
        Account acc = account(1L, 500);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(itemService.findItemOrThrow(4L)).thenReturn(sword);
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 4L)).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> {
            Inventory saved = inv.getArgument(0);
            saved.setIdInventory(100L);
            return saved;
        });
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PurchaseResultDTO result = inventoryService.buyItem(1L, 4L);

        verify(accountRepository).findByIdForUpdate(1L);
        assertThat(result.gcSpent()).isEqualTo(350);
        assertThat(result.account().gcAmount()).isEqualTo(150);
        assertThat(result.inventoryItem().idInventory()).isEqualTo(100L);
        assertThat(result.inventoryItem().quantity()).isEqualTo(1);
        assertThat(result.inventoryItem().equipped()).isFalse();
        assertThat(result.inventoryItem().acquiredAt()).isEqualTo(LocalDateTime.now(FIXED_CLOCK));
    }

    @Test
    void shouldAllowBuyingDifferentItemsOfSameArmorSlot() {
        Account acc = account(1L, 500);
        Item armor1 = equippable(6L, "escudo_madeira_1", "Escudo de madeira", 200, ItemType.EQUIPAMENTO, EquipmentSlot.ARMADURA);
        Item armor2 = equippable(7L, "armadura_ancia_1", "Armadura Anciã", 200, ItemType.ROUPA, EquipmentSlot.ARMADURA);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(itemService.findItemOrThrow(6L)).thenReturn(armor1);
        when(itemService.findItemOrThrow(7L)).thenReturn(armor2);
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 6L)).thenReturn(Optional.empty());
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 7L)).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PurchaseResultDTO p1 = inventoryService.buyItem(1L, 6L);
        PurchaseResultDTO p2 = inventoryService.buyItem(1L, 7L);

        assertThat(p1.inventoryItem().item().slug()).isEqualTo("escudo_madeira_1");
        assertThat(p2.inventoryItem().item().slug()).isEqualTo("armadura_ancia_1");
        assertThat(p2.account().gcAmount()).isEqualTo(100);
    }

    @Test
    void shouldStackConsumablesWhenBoughtMultipleTimes() {
        Account acc = account(1L, 200);
        Item potion = consumable(1L, "pocao_hp_1", "Poção HP", 50, ConsumableEffectType.HEAL_HP, 20);
        Inventory existing = new Inventory(55L, potion, acc, 1, false, LocalDateTime.now(FIXED_CLOCK).minusHours(1));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(itemService.findItemOrThrow(1L)).thenReturn(potion);
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 1L)).thenReturn(Optional.of(existing));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PurchaseResultDTO result = inventoryService.buyItem(1L, 1L);

        assertThat(result.inventoryItem().idInventory()).isEqualTo(55L);
        assertThat(result.inventoryItem().quantity()).isEqualTo(2);
        assertThat(result.gcSpent()).isEqualTo(50);
        assertThat(result.account().gcAmount()).isEqualTo(150);
    }

    @Test
    void shouldRejectPurchaseWhenGoldIsInsufficientWithoutModifyingAccountOrInventory() {
        Account acc = account(1L, 100);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(itemService.findItemOrThrow(4L)).thenReturn(sword);
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.buyItem(1L, 4L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Faltam 250 GC");

        assertThat(acc.getGcAmount()).isEqualTo(100);
        verify(inventoryRepository, never()).save(any());
        verify(accountRepository, never()).save(any());
    }

    @Test
    void shouldRejectSecondPurchaseOfNonConsumableItem() {
        Account acc = account(1L, 500);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);
        Inventory owned = new Inventory(10L, sword, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(itemService.findItemOrThrow(4L)).thenReturn(sword);
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 4L)).thenReturn(Optional.of(owned));

        assertThatThrownBy(() -> inventoryService.buyItem(1L, 4L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("já possui");

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void shouldSellUniqueEquippedItemAndDeleteRow() {
        Account acc = account(1L, 100);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);
        Inventory inv = new Inventory(10L, sword, acc, 1, true, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(10L, 1L)).thenReturn(Optional.of(inv));
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        SaleResultDTO result = inventoryService.sellItem(1L, 10L);

        verify(inventoryRepository).delete(inv);
        assertThat(result.idInventory()).isEqualTo(10L);
        assertThat(result.idItem()).isEqualTo(4L);
        assertThat(result.itemName()).isEqualTo("Espada Curta");
        assertThat(result.gcEarned()).isEqualTo(175);
        assertThat(result.remainingQuantity()).isZero();
        assertThat(result.wasEquipped()).isTrue();
        assertThat(result.account().gcAmount()).isEqualTo(275);
    }

    @Test
    void shouldDecrementQuantityWhenSellingStackedConsumableAndDeleteOnLastUnit() {
        Account acc = account(1L, 100);
        Item potion = consumable(1L, "pocao_hp_1", "Poção HP", 50, ConsumableEffectType.HEAL_HP, 20);
        Inventory stacked = new Inventory(20L, potion, acc, 2, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(20L, 1L)).thenReturn(Optional.of(stacked));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        SaleResultDTO firstSale = inventoryService.sellItem(1L, 20L);
        assertThat(firstSale.gcEarned()).isEqualTo(25);
        assertThat(firstSale.remainingQuantity()).isEqualTo(1);
        assertThat(firstSale.wasEquipped()).isFalse();
        verify(inventoryRepository).save(stacked);
        verify(inventoryRepository, never()).delete(any());

        SaleResultDTO secondSale = inventoryService.sellItem(1L, 20L);
        assertThat(secondSale.remainingQuantity()).isZero();
        assertThat(secondSale.account().gcAmount()).isEqualTo(150);
        verify(inventoryRepository).delete(stacked);
    }

    @Test
    void shouldThrowNotFoundWhenSellingMissingOrAnotherUsersInventoryItem() {
        Account acc = account(1L, 100);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.sellItem(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("inventário");
    }

    @Test
    void shouldUnequipOtherItemInSameSlotAcrossDifferentItemTypes() {
        Account acc = account(1L, 100);
        Item helmet = equippable(8L, "elmo_ferro_1", "Elmo de ferro", 250, ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE);
        Item wizardHat = equippable(9L, "chapeu_mago_1", "Chapéu de mago", 300, ItemType.ROUPA, EquipmentSlot.CAPACETE);

        Inventory equippedHelmet = new Inventory(11L, helmet, acc, 1, true, LocalDateTime.now(FIXED_CLOCK).minusDays(1));
        Inventory targetHat = new Inventory(12L, wizardHat, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(12L, 1L)).thenReturn(Optional.of(targetHat));
        when(inventoryRepository.findEquippedByAccountIdAndSlot(1L, EquipmentSlot.CAPACETE))
                .thenReturn(List.of(equippedHelmet));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

        InventoryItemDTO result = inventoryService.equip(1L, 12L);

        assertThat(equippedHelmet.getEquipped()).isFalse();
        assertThat(result.equipped()).isTrue();
        verify(inventoryRepository).saveAll(List.of(equippedHelmet));
        verify(inventoryRepository).save(targetHat);
    }

    @Test
    void shouldRejectEquippingConsumable() {
        Account acc = account(1L, 100);
        Item potion = consumable(1L, "pocao_hp_1", "Poção HP", 50, ConsumableEffectType.HEAL_HP, 20);
        Inventory invPotion = new Inventory(15L, potion, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(15L, 1L)).thenReturn(Optional.of(invPotion));

        assertThatThrownBy(() -> inventoryService.equip(1L, 15L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("consumíveis");
    }

    @Test
    void shouldBeIdempotentWhenEquippingAlreadyEquippedItem() {
        Account acc = account(1L, 100);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);
        Inventory targetSword = new Inventory(12L, sword, acc, 1, true, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(12L, 1L)).thenReturn(Optional.of(targetSword));

        InventoryItemDTO result = inventoryService.equip(1L, 12L);

        assertThat(result.equipped()).isTrue();
        verify(inventoryRepository, never()).findEquippedByAccountIdAndSlot(any(), any());
        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void shouldUnequipItem() {
        Account acc = account(1L, 100);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);
        Inventory targetSword = new Inventory(12L, sword, acc, 1, true, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(12L, 1L)).thenReturn(Optional.of(targetSword));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

        InventoryItemDTO result = inventoryService.unequip(1L, 12L);

        assertThat(result.equipped()).isFalse();
        verify(inventoryRepository).save(targetSword);
    }

    @Test
    void shouldUseHpPotionCappingAtMaxHpAndDecrementQuantity() {
        Account acc = account(1L, 50);
        acc.setHpAmount(88);
        Item potion = consumable(1L, "pocao_hp_1", "Poção HP", 50, ConsumableEffectType.HEAL_HP, 20);
        Inventory stacked = new Inventory(30L, potion, acc, 2, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(30L, 1L)).thenReturn(Optional.of(stacked));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        UseItemResultDTO result = inventoryService.useItem(1L, 30L);

        assertThat(result.effectType()).isEqualTo(ConsumableEffectType.HEAL_HP);
        assertThat(result.hpRestored()).isEqualTo(12);
        assertThat(result.xpGained()).isZero();
        assertThat(result.remainingQuantity()).isEqualTo(1);
        assertThat(result.account().hpAmount()).isEqualTo(100);
        verify(inventoryRepository).save(stacked);
        verify(inventoryRepository, never()).delete(any());
    }

    @Test
    void shouldRejectHpPotionWhenHpIsAlreadyFull() {
        Account acc = account(1L, 50);
        acc.setHpAmount(100);
        Item potion = consumable(1L, "pocao_hp_1", "Poção HP", 50, ConsumableEffectType.HEAL_HP, 20);
        Inventory inv = new Inventory(30L, potion, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(30L, 1L)).thenReturn(Optional.of(inv));

        assertThatThrownBy(() -> inventoryService.useItem(1L, 30L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cheio");

        verify(inventoryRepository, never()).delete(any());
    }

    @Test
    void shouldUseXpScrollTriggeringLevelUpHealGoldBonusAndDeleteLastUnit() {
        Account acc = new Account(1L, "Heroi1", "h1@levelup.com", "hash", ClassPlayer.MAGO, 1, 70, 60, 10);
        Item scroll = consumable(2L, "pergaminho_xp_1", "Pergaminho de XP", 150, ConsumableEffectType.GRANT_XP, 50);
        Inventory single = new Inventory(31L, scroll, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(31L, 1L)).thenReturn(Optional.of(single));
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        UseItemResultDTO result = inventoryService.useItem(1L, 31L);

        assertThat(result.effectType()).isEqualTo(ConsumableEffectType.GRANT_XP);
        assertThat(result.xpGained()).isEqualTo(50);
        assertThat(result.leveledUp()).isTrue();
        assertThat(result.levelsGained()).isEqualTo(1);
        assertThat(result.levelUpGoldBonus()).isEqualTo(50);
        assertThat(result.remainingQuantity()).isZero();
        assertThat(result.account().level()).isEqualTo(2);
        assertThat(result.account().xpAmount()).isEqualTo(20);
        assertThat(result.account().hpAmount()).isEqualTo(100);
        assertThat(result.account().gcAmount()).isEqualTo(60);
        verify(inventoryRepository).delete(single);
    }

    @Test
    void shouldRejectUseItemWhenNotConsumableOrNotOwned() {
        Account acc = account(1L, 50);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);
        Inventory invSword = new Inventory(12L, sword, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(inventoryRepository.findByIdAndAccountIdWithItem(12L, 1L)).thenReturn(Optional.of(invSword));

        assertThatThrownBy(() -> inventoryService.useItem(1L, 12L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("consumíveis");

        when(inventoryRepository.findByIdAndAccountIdWithItem(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.useItem(1L, 999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldFilterInventoryByTypeSlotAndEquipped() {
        Account acc = account(1L, 100);
        Item helmet = equippable(8L, "elmo_ferro_1", "Elmo de ferro", 250, ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE);
        Item sword = equippable(4L, "espada_curta_1", "Espada Curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA);

        Inventory invHelmet = new Inventory(11L, helmet, acc, 1, true, LocalDateTime.now(FIXED_CLOCK));
        Inventory invSword = new Inventory(12L, sword, acc, 1, false, LocalDateTime.now(FIXED_CLOCK));

        when(inventoryRepository.findByAccountIdAndItemTypeWithItem(1L, ItemType.EQUIPAMENTO))
                .thenReturn(List.of(invHelmet, invSword));
        when(inventoryRepository.findByAccountIdAndSlotWithItem(1L, EquipmentSlot.CAPACETE))
                .thenReturn(List.of(invHelmet));

        List<InventoryItemDTO> equippedArmas = inventoryService.listInventory(1L, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA, true);
        assertThat(equippedArmas).isEmpty();

        List<InventoryItemDTO> helmets = inventoryService.listInventory(1L, null, EquipmentSlot.CAPACETE, true);
        assertThat(helmets).hasSize(1);
        assertThat(helmets.getFirst().item().slug()).isEqualTo("elmo_ferro_1");
    }

    @Test
    void shouldRefusePatronOnlyItemForBasicPlan() {
        Account basic = account(1L, 1000);
        com.levelup.api.entities.Item crown = new com.levelup.api.entities.Item(20L, "coroa_patrono_1", "Coroa do Patrono", "", null,
                "coroa_patrono", 400, com.levelup.api.enums.ItemType.ROUPA, com.levelup.api.enums.EquipmentSlot.CAPACETE,
                null, null, null, true);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(java.util.Optional.of(basic));
        when(itemService.findItemOrThrow(20L)).thenReturn(crown);
        when(inventoryRepository.findByAccount_IdAccountAndItem_IdItem(1L, 20L)).thenReturn(java.util.Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> inventoryService.buyItem(1L, 20L))
                .isInstanceOf(com.levelup.api.exceptions.BusinessException.class)
                .hasMessageContaining("Patronos");
    }
}
