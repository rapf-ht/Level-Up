import { api } from "../api/client";
import { spriteIcon } from "../data/spriteArt";
import { SPRITES } from "../data/sprites";

/*
 * Estado do jogo vindo da API. É a única fonte de dados das telas: conta, missões, histórico,
 * áreas, catálogo de itens e inventário. Depois de cada ação, recarregamos o que mudou e
 * avisamos as telas com o evento "playerStateUpdated" (o hook useGameData escuta).
 */

const lower = (value) => (value ? value.toLowerCase() : value);
const typeOf = (missionType) => lower(missionType);
const difficultyOf = (difficulty) => lower(difficulty)?.normalize("NFD").replace(/[̀-ͯ]/g, "");

let state = {
  status: "idle", // idle | loading | ready | error
  error: null,
  account: null,
  player: { level: 1, xp: 0, gold: 0, hp: 100, maxHp: 100 },
  missions: [],
  history: [],
  areas: [],
  items: [],
  inventory: [],
};

function notify() {
  window.dispatchEvent(new Event("playerStateUpdated"));
}

export function getState() {
  return state;
}

function set(patch) {
  state = { ...state, ...patch };
  notify();
}

// ---------- Conversões do formato da API para o formato das telas ----------

export function toPlayer(account) {
  return {
    level: account.level,
    xp: account.xpAmount,
    gold: account.gcAmount,
    hp: account.hpAmount,
    maxHp: account.maxHp,
    // Escudo de HP: cada escudo segura uma diária esquecida
    shields: account.shieldCharges ?? 0,
    shieldSlots: account.shieldCapacity ?? 2,
  };
}

function toMission(quest, completedIds) {
  const type = typeOf(quest.missionType);
  return {
    id: quest.idQuest,
    title: quest.title,
    type,
    difficulty: difficultyOf(quest.difficulty),
    category: quest.area?.slug ?? "outros",
    dueDate: quest.dueDate ?? undefined,
    createdAt: quest.createdAt,
    status: type === "afazer" && completedIds.has(quest.idQuest) ? "completed" : "pending",
    // Missão em grupo do mural de uma guilda: um registro por dia, até o prazo
    group: quest.groupPostId ? { postId: quest.groupPostId, deadline: quest.groupDeadline } : null,
  };
}

function toHistoryEntry(record) {
  const kind = record.status === "COMPLETED" ? "done" : record.status === "FAILED" ? "miss" : null;
  if (!kind) return null;
  return {
    id: record.idAccomplish,
    missionId: record.idQuest,
    title: record.quest?.title ?? "",
    category: record.quest?.area?.slug ?? "outros",
    type: typeOf(record.quest?.missionType),
    kind,
    xp: record.xpEarned ?? 0,
    gold: record.gcEarned ?? 0,
    hp: record.hpLost ?? 0,
    at: record.completedAt ?? record.failedAt ?? record.createdAt,
  };
}

function toArea(area) {
  return { id: area.idArea, value: area.slug, label: area.label, color: lower(area.color), hint: area.hint, custom: area.custom };
}

function toItem(item) {
  // Itens sem sprite no banco (ex.: Armadura Anciã, Dragão Filhote) usam o desenho com o nome do slug
  const fallback = item.slug?.replace(/_\d+$/, "");
  const sprite = item.sprite ?? (SPRITES[fallback] ? fallback : undefined);
  return {
    idItem: item.idItem,
    id: item.slug,
    name: item.name,
    description: item.description,
    type: lower(item.type),
    slot: lower(item.slot) ?? null,
    price: item.gcPrice,
    sellPrice: item.sellPrice,
    sprite,
    icon: item.icon || (sprite ? spriteIcon(sprite) : ""),
    consumable: item.consumable,
    premiumOnly: Boolean(item.premiumOnly),
    effect: item.effectType ? { stat: item.effectType === "HEAL_HP" ? "hp" : "xp", value: item.effectValue } : null,
  };
}

function toInventoryEntry(entry) {
  return {
    idInventory: entry.idInventory,
    itemId: entry.item.slug,
    quantity: entry.quantity,
    equipped: Boolean(entry.equipped),
    acquiredAt: entry.acquiredAt,
  };
}

// ---------- Carregamento ----------

export async function loadAccount() {
  const account = await api("/api/account/me");
  set({ account, player: toPlayer(account) });
  return account;
}

export async function loadMissions() {
  const [quests, records] = await Promise.all([api("/api/quests"), api("/api/accomplish")]);
  const history = records.map(toHistoryEntry).filter(Boolean).sort((a, b) => (a.at ?? "").localeCompare(b.at ?? ""));
  const completedIds = new Set(history.filter((h) => h.kind === "done").map((h) => h.missionId));
  set({ missions: quests.map((quest) => toMission(quest, completedIds)), history });
}

export async function loadAreas() {
  const areas = await api("/api/areas");
  set({ areas: areas.map(toArea) });
}

export async function loadInventory() {
  const [items, inventory] = await Promise.all([
    state.items.length ? Promise.resolve(null) : api("/api/items"),
    api("/api/inventory"),
  ]);
  set({ ...(items ? { items: items.map(toItem) } : {}), inventory: inventory.map(toInventoryEntry) });
}

// Atualiza a conta a partir do AccountDTO que vem junto em várias respostas da API
export function applyAccount(account) {
  if (account) set({ account, player: toPlayer(account) });
}

// Carrega tudo de uma vez. Chamadas repetidas enquanto carrega reaproveitam a mesma requisição.
let loading = null;
export function loadAll() {
  if (loading) return loading;
  set({ status: "loading", error: null });
  loading = Promise.all([loadAccount(), loadMissions(), loadAreas(), loadInventory()])
    .then(() => set({ status: "ready" }))
    .catch((error) => set({ status: "error", error: error.message }))
    .finally(() => {
      loading = null;
    });
  return loading;
}

export function resetStore() {
  state = { ...state, status: "idle", error: null, account: null, missions: [], history: [], areas: [], inventory: [] };
}
