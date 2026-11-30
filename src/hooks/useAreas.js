import { useSyncExternalStore } from "react";
import { getAreas, subscribeAreas } from "../data/areas";

export function useAreas() {
  return useSyncExternalStore(subscribeAreas, getAreas);
}
