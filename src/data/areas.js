import { api } from "../api/client";
import { getState, loadAreas, loadMissions } from "../store/gameStore";

// Áreas da vida, pela API: as padrão do jogo (criadas pelo backend) e as que o jogador cria.
// A cor é o nome de uma cor da paleta (--area-<cor> no CSS), legível no tema escuro e no claro.

export const AREA_COLORS = [
  { key: "rosa", label: "Rosa" },
  { key: "roxo", label: "Roxo" },
  { key: "azul", label: "Azul" },
  { key: "ciano", label: "Ciano" },
  { key: "verde", label: "Verde" },
  { key: "lima", label: "Lima" },
  { key: "laranja", label: "Laranja" },
  { key: "cinza", label: "Cinza" },
];

// Plano básico: até 3 áreas criadas pelo jogador. Patronos não têm limite (regra do backend).
export const FREE_CUSTOM_AREAS = 3;

function withColor(area) {
  return { ...area, colorKey: area.color, color: `var(--area-${area.color})` };
}

const OTHER = { value: "outros", label: "Outros", color: "outros", hint: "Missões sem área." };
export const OTHER_AREA = withColor(OTHER);

// Guarda o resultado para devolver a mesma lista enquanto as áreas não mudarem
let cachedSource = null;
let cachedAreas = [];

// Áreas que aparecem no menu (sem "Outros", que é tratada à parte)
export function getAreas() {
  const source = getState().areas;
  if (source !== cachedSource) {
    cachedSource = source;
    cachedAreas = source.filter((area) => area.value !== OTHER.value).map(withColor);
  }
  return cachedAreas;
}

export function getArea(value) {
  if (value === OTHER.value) return OTHER_AREA;
  return getAreas().find((area) => area.value === value) ?? OTHER_AREA;
}

export function customAreaSlots() {
  if (getState().account?.isPremium) return { used: 0, limit: Infinity, left: Infinity };
  const used = getAreas().filter((area) => area.custom).length;
  return { used, limit: FREE_CUSTOM_AREAS, left: Math.max(FREE_CUSTOM_AREAS - used, 0) };
}

const byValue = (value) => getAreas().find((area) => area.value === value);

// Devolve o slug da área criada
export async function createArea({ label, color }) {
  const area = await api("/api/areas", { method: "POST", body: { label: label.trim(), color: color.toUpperCase() } });
  await loadAreas();
  return area.slug;
}

export async function updateArea(value, { label, color }) {
  const area = byValue(value);
  await api(`/api/areas/${area.id}`, { method: "PATCH", body: { label: label.trim(), color: color.toUpperCase(), hint: area.hint } });
  await loadAreas();
}

// O backend move as missões da área apagada para "Outros"
export async function deleteArea(value) {
  await api(`/api/areas/${byValue(value).id}`, { method: "DELETE" });
  await Promise.all([loadAreas(), loadMissions()]);
}

export function subscribeAreas(listener) {
  window.addEventListener("playerStateUpdated", listener);
  return () => window.removeEventListener("playerStateUpdated", listener);
}
