import { ApiError, api, clearToken, getToken, storeToken } from "./client";
import { applyAccount as applyToStore, loadMissions, resetStore } from "../store/gameStore";

// Classe no formato do backend (enum ClassPlayer) e no formato das telas
const toApiClass = (name) => name.normalize("NFD").replace(/[̀-ͯ]/g, "").toUpperCase();
// Nova sessão: guarda o token e limpa o que estava carregado de outra conta.
// O layout principal carrega missões, áreas e inventário da conta nova ao abrir.
function startSession(auth) {
  storeToken(auth.token, auth.expiresIn);
  resetStore();
  applyToStore(auth.account);
  return auth.account;
}

// Mensagens do backend trocadas pelo tom do app, e erros de campo com os nomes dos campos da tela
const MESSAGES = {
  "Credenciais inválidas.": "E-mail ou senha incorretos.",
  "Email já cadastrado.": "Já existe uma conta com esse e-mail. Tente entrar.",
  "Username já está em uso.": "Esse nome de personagem já está em uso. Escolha outro.",
};
const FIELDS = { username: "name", email: "email", password: "password", classPlayer: "playerClass" };

function friendly(error) {
  if (!(error instanceof ApiError)) throw error;
  const fieldErrors = {};
  Object.entries(error.fieldErrors).forEach(([field, message]) => {
    fieldErrors[FIELDS[field] ?? field] = message.replace(/^Username/, "Nome do personagem");
  });
  // Conflitos de nome e e-mail aparecem ao lado do campo, onde a pessoa está olhando
  if (error.message === "Username já está em uso.") fieldErrors.name = MESSAGES[error.message];
  if (error.message === "Email já cadastrado.") fieldErrors.email = MESSAGES[error.message];
  return new ApiError(MESSAGES[error.message] ?? error.message, { status: error.status, fieldErrors });
}

export async function login({ email, password }) {
  try {
    return startSession(await api("/api/account/login", { method: "POST", auth: false, body: { email, password } }));
  } catch (error) {
    throw friendly(error);
  }
}

export async function register({ name, email, password, playerClass }) {
  try {
    const auth = await api("/api/account/register", {
      method: "POST",
      auth: false,
      body: { username: name, email, password, classPlayer: toApiClass(playerClass) },
    });
    return startSession(auth);
  } catch (error) {
    throw friendly(error);
  }
}

export async function updateAccount({ name, playerClass }) {
  try {
    applyToStore(await api("/api/account/me", { method: "PATCH", body: { username: name, classPlayer: toApiClass(playerClass) } }));
  } catch (error) {
    throw friendly(error);
  }
}

export async function deleteAccount() {
  await api("/api/account/me", { method: "DELETE" });
  clearToken();
  resetStore();
}

export async function setPremium(active) {
  applyToStore(await api("/api/account/me/premium", { method: active ? "POST" : "DELETE" }));
}

// Boas-vindas: cria o pacote inicial de missões das áreas escolhidas (ou nenhum, com skip)
export async function applyStarterPack({ areas = [], complete = false, skip = false }) {
  const result = await api("/api/account/me/starter-pack", { method: "POST", body: { areas, complete, skip } });
  if (result.created > 0) await loadMissions();
  applyToStore(result.account);
  return result.created;
}

export async function requestPasswordReset(email) {
  await api("/api/account/password/forgot", { method: "POST", auth: false, body: { email } });
}

export async function resetPassword({ token, password }) {
  try {
    await api("/api/account/password/reset", { method: "POST", auth: false, body: { token, password } });
  } catch (error) {
    throw friendly(error);
  }
}

export function logout() {
  clearToken();
  resetStore();
}

export const isLoggedIn = () => Boolean(getToken());
