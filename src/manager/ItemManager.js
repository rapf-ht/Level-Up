import { api } from "../api/client";
import { applyAccount, getState, loadInventory } from "../store/gameStore";

/*
 * Catálogo do Bazar e inventário do jogador, pela API do backend.
 * O item é identificado nas telas pelo slug (ex.: "elmo_ferro_1"). A camada do avatar vem do campo
 * `sprite` (src/data/sprites.js); para trocar por arte própria, o backend pode mandar um `icon` em PNG.
 */

export const EQUIPMENT_SLOTS = [
  { id: "capacete", label: "capacete", side: "left" },
  { id: "armadura", label: "armadura", side: "left" },
  { id: "calca", label: "calça", side: "left" },
  { id: "bota", label: "bota", side: "left" },
  { id: "arma", label: "arma", side: "right" },
  { id: "cenario", label: "cenário", side: "right" },
  { id: "pet", label: "pet", side: "right" },
  { id: "casa", label: "casa", side: "right" },
];

const failure = (error) => ({ success: false, message: error.message });

export const ItemManager = {
  getCatalog: () => getState().items,

  getItem: (slug) => getState().items.find((item) => item.id === slug) ?? null,

  getInventory: () => getState().inventory,

  getItemQuantity: (slug) => getState().inventory.find((entry) => entry.itemId === slug)?.quantity ?? 0,

  // { [espaço]: slug do item equipado }
  getEquipped: () => {
    const equipped = {};
    getState().inventory.forEach((entry) => {
      if (!entry.equipped) return;
      const item = ItemManager.getItem(entry.itemId);
      if (item?.slot) equipped[item.slot] = item.id;
    });
    return equipped;
  },

  getEquippedItemInSlot: (slotId) => {
    const slug = ItemManager.getEquipped()[slotId];
    return slug ? ItemManager.getItem(slug) : null;
  },

  // Itens da mochila com os dados do catálogo
  getInventoryWithDetails: () =>
    getState().inventory
      .map((entry) => {
        const item = ItemManager.getItem(entry.itemId);
        return item ? { ...item, quantity: entry.quantity, idInventory: entry.idInventory, equipped: entry.equipped } : null;
      })
      .filter(Boolean),

  buyItem: async (slug) => {
    const item = ItemManager.getItem(slug);
    try {
      const result = await api(`/api/inventory/items/${item.idItem}/buy`, { method: "POST" });
      applyAccount(result.account);
      await loadInventory();
      return { success: true, message: `Compra concluída: ${item.name} está na sua mochila.` };
    } catch (error) {
      return failure(error);
    }
  },

  sellItem: async (slug) => {
    const entry = getState().inventory.find((inv) => inv.itemId === slug);
    try {
      const result = await api(`/api/inventory/${entry.idInventory}/sell`, { method: "POST" });
      applyAccount(result.account);
      await loadInventory();
      return { success: true, message: `Você vendeu ${result.itemName} por ${result.gcEarned} de ouro.` };
    } catch (error) {
      return failure(error);
    }
  },

  equipItem: async (slug) => {
    const entry = getState().inventory.find((inv) => inv.itemId === slug);
    try {
      await api(`/api/inventory/${entry.idInventory}/equip`, { method: "PATCH" });
      await loadInventory();
      return { success: true, message: `Item equipado: ${ItemManager.getItem(slug).name}.` };
    } catch (error) {
      return failure(error);
    }
  },

  unequipSlot: async (slotId) => {
    const slug = ItemManager.getEquipped()[slotId];
    const entry = getState().inventory.find((inv) => inv.itemId === slug);
    if (!entry) return { success: true };
    try {
      await api(`/api/inventory/${entry.idInventory}/unequip`, { method: "PATCH" });
      await loadInventory();
      return { success: true, message: `Item removido: ${ItemManager.getItem(slug).name}.` };
    } catch (error) {
      return failure(error);
    }
  },

  // Usa um consumível (poção de HP, pergaminho de XP)
  consumeItem: async (slug) => {
    const entry = getState().inventory.find((inv) => inv.itemId === slug);
    try {
      const result = await api(`/api/inventory/${entry.idInventory}/use`, { method: "POST" });
      applyAccount(result.account);
      await loadInventory();
      if (result.leveledUp) window.dispatchEvent(new CustomEvent("gameEvent", { detail: { type: "levelup", level: result.account.level } }));
      const effect = result.hpRestored > 0 ? `+${result.hpRestored} de HP` : `+${result.xpGained} XP`;
      return { success: true, message: `Você usou ${result.itemName}: ${effect}.` };
    } catch (error) {
      return failure(error);
    }
  },
};
