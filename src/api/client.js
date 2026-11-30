// Cliente HTTP da API do Level-Up (backend Spring em /backend).
// O endereço vem de VITE_API_URL (arquivo .env.local); sem ele, usa o backend local na porta 8080.
export const API_URL = (import.meta.env.VITE_API_URL ?? "http://localhost:8080").replace(/\/$/, "");

const TOKEN_KEY = "session";

export class ApiError extends Error {
  constructor(message, { status = 0, fieldErrors = {} } = {}) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

// Mostra uma falha de ação no aviso de erro global (componente ErrorToast)
export function reportError(error) {
  window.dispatchEvent(new CustomEvent("appError", { detail: error?.message ?? String(error) }));
}

export function getToken() {
  try {
    const session = JSON.parse(localStorage.getItem(TOKEN_KEY));
    if (!session?.token || Date.now() >= session.expiresAt) return null;
    return session.token;
  } catch {
    return null;
  }
}

export function storeToken(token, expiresInMs) {
  localStorage.setItem(TOKEN_KEY, JSON.stringify({ token, expiresAt: Date.now() + expiresInMs }));
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

/**
 * Faz uma chamada à API e devolve o JSON da resposta.
 * Erros viram ApiError com a mensagem do backend (ApiErrorDTO) e os erros por campo.
 */
export async function api(path, { method = "GET", body, auth = true } = {}) {
  const headers = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const token = auth ? getToken() : null;
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError("Não foi possível falar com o servidor. Verifique sua conexão e tente de novo em instantes.");
  }

  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && auth) clearToken();
    throw new ApiError(data?.message ?? "Algo deu errado no servidor. Tente de novo em instantes.", {
      status: response.status,
      fieldErrors: data?.fieldErrors ?? {},
    });
  }
  return data;
}
