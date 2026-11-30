package com.levelup.api.config;

import com.levelup.api.entities.Item;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import com.levelup.api.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemCatalogSeederTest {

    @Mock
    private ItemRepository itemRepository;

    private ItemCatalogSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new ItemCatalogSeeder(itemRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSeedFull16ItemCatalogWhenEmpty() {
        when(itemRepository.findAllSlugs()).thenReturn(Set.of());

        seeder.run(new DefaultApplicationArguments());

        ArgumentCaptor<List<Item>> captor = ArgumentCaptor.forClass(List.class);
        verify(itemRepository).saveAll(captor.capture());

        List<Item> seeded = captor.getValue();
        assertThat(seeded).hasSize(16);
        assertThat(seeded).filteredOn(Item::isPremiumOnly).extracting(Item::getSlug)
                .containsExactlyInAnyOrder("coroa_patrono_1", "cenario_castelo_1");
        assertThat(seeded).extracting(Item::getSlug).containsExactly(
                "pocao_hp_1",
                "pergaminho_xp_1",
                "calca_viajante_1",
                "casa_nova_1",
                "botas_couro_1",
                "escudo_madeira_1",
                "armadura_ancia_1",
                "elmo_ferro_1",
                "chapeu_mago_1",
                "espada_curta_1",
                "cenario_floresta_1",
                "cenario_taverna_1",
                "pet_slime_1",
                "coroa_patrono_1",
                "cenario_castelo_1",
                "dragao_filhote_1"
        );
        Item potion = seeded.get(0);
        assertThat(potion.isConsumable()).isTrue();
        assertThat(potion.getEffectType()).isEqualTo(ConsumableEffectType.HEAL_HP);
        assertThat(potion.getEffectValue()).isEqualTo(20);
        assertThat(potion.getSlot()).isNull();

        Item sword = seeded.get(9);
        assertThat(sword.getItemType()).isEqualTo(ItemType.EQUIPAMENTO);
        assertThat(sword.getSlot()).isEqualTo(EquipmentSlot.ARMA);
        assertThat(sword.getSprite()).isEqualTo("espada_curta");
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSeedOnlyMissingSlugsWhenPartiallyPopulated() {
        when(itemRepository.findAllSlugs()).thenReturn(Set.of(
                "armadura_ancia_1",
                "casa_nova_1",
                "dragao_filhote_1",
                "espada_curta_1",
                "escudo_madeira_1"
        ));

        seeder.run(new DefaultApplicationArguments());

        ArgumentCaptor<List<Item>> captor = ArgumentCaptor.forClass(List.class);
        verify(itemRepository).saveAll(captor.capture());

        List<Item> seeded = captor.getValue();
        assertThat(seeded).hasSize(11);
        assertThat(seeded).extracting(Item::getSlug).doesNotContain(
                "armadura_ancia_1",
                "casa_nova_1",
                "dragao_filhote_1",
                "espada_curta_1",
                "escudo_madeira_1"
        );
    }

    @Test
    void shouldSkipSeedingWhenAllCatalogSlugsExist() {
        when(itemRepository.findAllSlugs()).thenReturn(Set.of(
                "pocao_hp_1",
                "pergaminho_xp_1",
                "calca_viajante_1",
                "casa_nova_1",
                "botas_couro_1",
                "escudo_madeira_1",
                "armadura_ancia_1",
                "elmo_ferro_1",
                "chapeu_mago_1",
                "espada_curta_1",
                "cenario_floresta_1",
                "cenario_taverna_1",
                "pet_slime_1",
                "coroa_patrono_1",
                "cenario_castelo_1",
                "dragao_filhote_1"
        ));

        seeder.run(new DefaultApplicationArguments());

        verify(itemRepository, never()).saveAll(any());
    }
}
