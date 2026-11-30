package com.levelup.api.config;

import com.levelup.api.entities.Item;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import com.levelup.api.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "items", havingValue = "true", matchIfMissing = true)
public class ItemCatalogSeeder implements ApplicationRunner {

    private final ItemRepository itemRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Set<String> existingSlugs = itemRepository.findAllSlugs();

        List<Item> catalog = List.of(
                new Item(null, "pocao_hp_1", "Poção HP", "Restaura 20 HP instantaneamente ao ser usada.", "/ui/pocao.png", null, 50, ItemType.CONSUMIVEL, null, ConsumableEffectType.HEAL_HP, 20, null),
                new Item(null, "pergaminho_xp_1", "Pergaminho de XP", "Concede 50 XP ao ser usado.", "/ui/pergaminho.png", null, 150, ItemType.CONSUMIVEL, null, ConsumableEffectType.GRANT_XP, 50, null),
                new Item(null, "calca_viajante_1", "Calça de viajante", "Tecido verde e resistente para longas caminhadas.", null, "calca_viajante", 120, ItemType.ROUPA, EquipmentSlot.CALCA, null, null, null),
                new Item(null, "casa_nova_1", "Casa Nova", "Um lar aconchegante para descansar após as missões.", "/banners/banner_casa.png", null, 150, ItemType.CASA, EquipmentSlot.CASA, null, null, null),
                new Item(null, "botas_couro_1", "Botas de couro", "Para quem não para de andar.", null, "botas_couro", 150, ItemType.EQUIPAMENTO, EquipmentSlot.BOTA, null, null, null),
                new Item(null, "escudo_madeira_1", "Escudo de madeira", "Proteção básica feita de carvalho.", "/ui/escudo.png", "escudo_madeira", 200, ItemType.EQUIPAMENTO, EquipmentSlot.ARMADURA, null, null, null),
                new Item(null, "armadura_ancia_1", "Armadura Anciã", "Vestes encantadas de um herói esquecido.", null, null, 200, ItemType.ROUPA, EquipmentSlot.ARMADURA, null, null, null),
                new Item(null, "elmo_ferro_1", "Elmo de ferro", "Protege a cabeça e impõe respeito na guilda.", null, "elmo_ferro", 250, ItemType.EQUIPAMENTO, EquipmentSlot.CAPACETE, null, null, null),
                new Item(null, "chapeu_mago_1", "Chapéu de mago", "Pontudo, roxo e com estrelas. Não dá poderes, mas dá estilo.", null, "chapeu_mago", 300, ItemType.ROUPA, EquipmentSlot.CAPACETE, null, null, null),
                new Item(null, "espada_curta_1", "Espada curta", "Uma lâmina leve para iniciantes.", "/ui/espada.png", "espada_curta", 350, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA, null, null, null),
                new Item(null, "cenario_floresta_1", "Cenário: floresta", "Céu aberto e árvores atrás do seu personagem.", null, "cenario_floresta", 400, ItemType.CENARIO, EquipmentSlot.CENARIO, null, null, null),
                new Item(null, "cenario_taverna_1", "Cenário: taverna", "Paredes de madeira e uma janela acesa.", null, "cenario_taverna", 400, ItemType.CENARIO, EquipmentSlot.CENARIO, null, null, null),
                new Item(null, "pet_slime_1", "Slime de estimação", "Pequeno, verde e sempre ao seu lado.", null, "pet_slime", 500, ItemType.PET, EquipmentSlot.PET, null, null, null),
                // Bazar do Patrono: itens exclusivos
                new Item(null, "coroa_patrono_1", "Coroa do Patrono", "Dourada e reluzente. Só os Patronos podem usar.", null, "coroa_patrono", 400, ItemType.ROUPA, EquipmentSlot.CAPACETE, null, null, null, true),
                new Item(null, "cenario_castelo_1", "Cenário: castelo", "As torres do castelo ao entardecer, atrás do seu personagem.", null, "cenario_castelo", 600, ItemType.CENARIO, EquipmentSlot.CENARIO, null, null, null, true),
                new Item(null, "dragao_filhote_1", "Dragão Filhote", "Um companheiro leal que solta faíscas.", null, null, 500, ItemType.PET, EquipmentSlot.PET, null, null, null)
        );

        List<Item> missing = catalog.stream()
                .filter(item -> !existingSlugs.contains(item.getSlug()))
                .toList();

        // Itens que já existiam antes da marcação de exclusivos do Patrono: acerta o campo
        catalog.stream()
                .filter(Item::isPremiumOnly)
                .filter(item -> existingSlugs.contains(item.getSlug()))
                .forEach(item -> itemRepository.findBySlug(item.getSlug())
                        .filter(saved -> !saved.isPremiumOnly())
                        .ifPresent(saved -> saved.setPremiumOnly(true)));

        if (missing.isEmpty()) {
            return;
        }

        itemRepository.saveAll(missing);
        log.info("Catálogo populado com {} novos itens.", missing.size());
    }
}
