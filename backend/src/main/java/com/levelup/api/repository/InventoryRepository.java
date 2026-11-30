package com.levelup.api.repository;

import com.levelup.api.entities.Inventory;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    @Query("""
            SELECT inv FROM Inventory inv
            JOIN FETCH inv.item i
            LEFT JOIN FETCH i.quest
            WHERE inv.account.idAccount = :accountId
            ORDER BY inv.acquiredAt DESC, inv.idInventory DESC
            """)
    List<Inventory> findAllByAccountIdWithItem(@Param("accountId") Long accountId);

    @Query("""
            SELECT inv FROM Inventory inv
            JOIN FETCH inv.item i
            LEFT JOIN FETCH i.quest
            WHERE inv.account.idAccount = :accountId
              AND i.itemType = :itemType
            ORDER BY inv.acquiredAt DESC, inv.idInventory DESC
            """)
    List<Inventory> findByAccountIdAndItemTypeWithItem(
            @Param("accountId") Long accountId,
            @Param("itemType") ItemType itemType
    );

    @Query("""
            SELECT inv FROM Inventory inv
            JOIN FETCH inv.item i
            LEFT JOIN FETCH i.quest
            WHERE inv.account.idAccount = :accountId
              AND i.slot = :slot
            ORDER BY inv.acquiredAt DESC, inv.idInventory DESC
            """)
    List<Inventory> findByAccountIdAndSlotWithItem(
            @Param("accountId") Long accountId,
            @Param("slot") EquipmentSlot slot
    );

    @Query("""
            SELECT inv FROM Inventory inv
            JOIN FETCH inv.item i
            LEFT JOIN FETCH i.quest
            WHERE inv.idInventory = :inventoryId
              AND inv.account.idAccount = :accountId
            """)
    Optional<Inventory> findByIdAndAccountIdWithItem(
            @Param("inventoryId") Long inventoryId,
            @Param("accountId") Long accountId
    );

    @Query("""
            SELECT inv FROM Inventory inv
            JOIN FETCH inv.item i
            WHERE inv.account.idAccount = :accountId
              AND i.slot = :slot
              AND inv.equipped = true
            """)
    List<Inventory> findEquippedByAccountIdAndSlot(
            @Param("accountId") Long accountId,
            @Param("slot") EquipmentSlot slot
    );

    Optional<Inventory> findByAccount_IdAccountAndItem_IdItem(Long accountId, Long itemId);

    // Itens equipados de várias contas (avatares na Taverna)
    @Query("""
            SELECT i FROM Inventory i JOIN FETCH i.item
            WHERE i.equipped = true AND i.account.idAccount IN :ids
            """)
    List<Inventory> findEquippedByAccountIds(@Param("ids") java.util.Collection<Long> ids);
}
