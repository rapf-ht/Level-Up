import { getState } from "../store/gameStore";

const fromApiClass = (value) => (value ? value.charAt(0) + value.slice(1).toLowerCase() : "Guerreiro");

// Nome, classe e e-mail do jogador logado, a partir da conta carregada da API
export function getProfile() {
  const account = getState().account;
  return {
    name: account?.username ?? "",
    playerClass: fromApiClass(account?.classPlayer),
    email: account?.email ?? "",
    premium: Boolean(account?.isPremium),
  };
}
