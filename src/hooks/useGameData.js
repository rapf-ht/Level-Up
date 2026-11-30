import { useSyncExternalStore } from "react";
import { getState } from "../store/gameStore";

function subscribe(listener) {
  window.addEventListener("playerStateUpdated", listener);
  return () => window.removeEventListener("playerStateUpdated", listener);
}

// Estado do jogo carregado da API: { status, error, account, player, missions, history, areas, items, inventory }
export function useGameData() {
  return useSyncExternalStore(subscribe, getState);
}
