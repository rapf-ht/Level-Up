import { EQUIPMENT_SLOTS } from "../manager/ItemManager";

// Categorias de itens (Bazar e mochila), pelo lugar onde o item vai: consumível, no corpo,
// atrás do personagem, ao lado dele ou como casa.
export const ITEM_CATEGORIES = [
  { value: null, label: "Todos" },
  { value: "pocoes", label: "Poções" },
  { value: "equipamentos", label: "Equipamentos" },
  { value: "cenarios", label: "Cenários" },
  { value: "mascotes", label: "Mascotes" },
  { value: "casas", label: "Casas" },
];

export function categoryOf(item) {
  if (!item.slot) return "pocoes";
  if (item.slot === "cenario") return "cenarios";
  if (item.slot === "pet") return "mascotes";
  if (item.slot === "casa") return "casas";
  return "equipamentos";
}

// Etiqueta do cartão: o espaço do equipamento (Capacete, Arma...) ou a categoria
export function tagFor(item) {
  if (!item.slot) return "Poção";
  if (item.slot === "cenario") return "Cenário";
  if (item.slot === "pet") return "Mascote";
  if (item.slot === "casa") return "Casa";
  const label = EQUIPMENT_SLOTS.find((slot) => slot.id === item.slot)?.label ?? item.slot;
  return label.charAt(0).toUpperCase() + label.slice(1);
}
