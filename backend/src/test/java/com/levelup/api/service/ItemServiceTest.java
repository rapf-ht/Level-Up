package com.levelup.api.service;

import com.levelup.api.dtos.ItemDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Area;
import com.levelup.api.entities.Item;
import com.levelup.api.entities.Quest;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(itemRepository);
    }

    @Test
    void shouldListAllItemsOrderedWhenFiltersAreNull() {
        Item casa = new Item(1L, "casa_nova_1", "Casa Nova", "Desc", "/banners/banner_casa.png", null, 150, ItemType.CASA, EquipmentSlot.CASA, null, null, null);
        Item espada = new Item(2L, "espada_curta_1", "Espada Curta", "Desc", "/ui/espada.png", "espada_curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA, null, null, null);
        when(itemRepository.findAllByOrderByGcPriceAscIdItemAsc()).thenReturn(List.of(casa, espada));

        List<ItemDTO> result = itemService.listCatalog(null, null);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).name()).isEqualTo("Casa Nova");
        assertThat(result.get(1).sellPrice()).isEqualTo(175);
        assertThat(result.get(1).slot()).isEqualTo(EquipmentSlot.ARMA);
        verify(itemRepository).findAllByOrderByGcPriceAscIdItemAsc();
    }

    @Test
    void shouldListFilteredItemsByTypeOnly() {
        Item pocao = new Item(1L, "pocao_hp_1", "Poção HP", "Cura", "/ui/pocao.png", null, 50, ItemType.CONSUMIVEL, null, ConsumableEffectType.HEAL_HP, 20, null);
        when(itemRepository.findByItemTypeOrderByGcPriceAscIdItemAsc(ItemType.CONSUMIVEL))
                .thenReturn(List.of(pocao));

        List<ItemDTO> result = itemService.listCatalog(ItemType.CONSUMIVEL, null);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().type()).isEqualTo(ItemType.CONSUMIVEL);
        assertThat(result.getFirst().consumable()).isTrue();
        verify(itemRepository).findByItemTypeOrderByGcPriceAscIdItemAsc(ItemType.CONSUMIVEL);
    }

    @Test
    void shouldListFilteredItemsBySlotOnly() {
        Item hat = new Item(9L, "chapeu_mago_1", "Chapéu de mago", "Desc", null, "chapeu_mago", 300, ItemType.ROUPA, EquipmentSlot.CAPACETE, null, null, null);
        when(itemRepository.findBySlotOrderByGcPriceAscIdItemAsc(EquipmentSlot.CAPACETE))
                .thenReturn(List.of(hat));

        List<ItemDTO> result = itemService.listCatalog(null, EquipmentSlot.CAPACETE);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().slot()).isEqualTo(EquipmentSlot.CAPACETE);
        verify(itemRepository).findBySlotOrderByGcPriceAscIdItemAsc(EquipmentSlot.CAPACETE);
    }

    @Test
    void shouldListFilteredItemsByTypeAndSlotTogether() {
        Item helmet = new Item(8L, "elmo_ferro_1", "Elmo de ferro", "Desc", null, "elmo_ferro", 250, ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE, null, null, null);
        when(itemRepository.findByItemTypeAndSlotOrderByGcPriceAscIdItemAsc(ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE))
                .thenReturn(List.of(helmet));

        List<ItemDTO> result = itemService.listCatalog(ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().slug()).isEqualTo("elmo_ferro_1");
        verify(itemRepository).findByItemTypeAndSlotOrderByGcPriceAscIdItemAsc(ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE);
    }

    @Test
    void shouldMapAllFieldsIncludingSlotConsumableAndQuestIdOnGetById() {
        Account owner = new Account(1L, "Heroi", "h@levelup.com", "hash", ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Area saude = new Area(1L, "saude", "Saúde", AreaColor.ROSA, null, false, null);
        Quest quest = new Quest(42L, "Desafio Lendário", null, 100, 50, QuestDifficulty.LENDARIO, MissionType.AFAZER, null, saude, owner, LocalDateTime.now());
        Item sword = new Item(10L, "espada_curta_1", "Espada Curta", "Lâmina", "/ui/espada.png", "espada_curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA, null, null, quest);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(sword));

        ItemDTO dto = itemService.getById(10L);

        assertThat(dto.idItem()).isEqualTo(10L);
        assertThat(dto.slug()).isEqualTo("espada_curta_1");
        assertThat(dto.sprite()).isEqualTo("espada_curta");
        assertThat(dto.gcPrice()).isEqualTo(350);
        assertThat(dto.sellPrice()).isEqualTo(175);
        assertThat(dto.slot()).isEqualTo(EquipmentSlot.ARMA);
        assertThat(dto.effectType()).isNull();
        assertThat(dto.consumable()).isFalse();
        assertThat(dto.idQuest()).isEqualTo(42L);
    }

    @Test
    void shouldThrowResourceNotFoundWhenItemDoesNotExist() {
        when(itemRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Item não encontrado");
    }
}
