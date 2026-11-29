package com.levelup.api.repository;

import com.levelup.api.entities.Item;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    @EntityGraph(attributePaths = "quest")
    List<Item> findAllByOrderByGcPriceAscIdItemAsc();

    @EntityGraph(attributePaths = "quest")
    List<Item> findByItemTypeOrderByGcPriceAscIdItemAsc(ItemType itemType);

    @EntityGraph(attributePaths = "quest")
    List<Item> findBySlotOrderByGcPriceAscIdItemAsc(EquipmentSlot slot);

    @EntityGraph(attributePaths = "quest")
    List<Item> findByItemTypeAndSlotOrderByGcPriceAscIdItemAsc(ItemType itemType, EquipmentSlot slot);

    Optional<Item> findBySlug(String slug);

    @Query("SELECT i.slug FROM Item i")
    Set<String> findAllSlugs();
}
