import { api } from "./client";
import { applyAccount, loadMissions } from "../store/gameStore";

/*
 * Taverna: ranking, perfis, amigos, guildas, mural e conquistas, pela API do backend.
 */

const post = (path, body) => api(path, { method: "POST", body });
const patch = (path, body) => api(path, { method: "PATCH", body });
const del = (path) => api(path, { method: "DELETE" });
const q = (value) => encodeURIComponent(value);

// Converte os valores da API ("LENDÁRIO", "DIARIA") para as chaves usadas nas telas ("lendario", "diaria")
export const toKey = (value) => value?.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();
const toApiEnum = (value) => value?.normalize("NFD").replace(/[̀-ͯ]/g, "").toUpperCase();

function emitGameEvent(detail) {
  window.dispatchEvent(new CustomEvent("gameEvent", { detail }));
}

export const Social = {
  ranking: (scope = "global") => api(`/api/ranking?scope=${scope === "amigos" ? "friends" : "global"}`),
  searchPlayers: (text) => api(`/api/players?search=${q(text)}`),
  profile: (username) => api(`/api/players/${q(username)}`),

  friends: () => api("/api/friends"),
  requestFriend: (username) => post("/api/friends/requests", { username }),
  acceptFriend: (id) => post(`/api/friends/requests/${id}/accept`),
  // Recusa um pedido, cancela um enviado ou desfaz a amizade
  removeFriend: (id) => del(`/api/friends/${id}`),

  guilds: (search = "") => api(`/api/guilds?search=${q(search)}`),
  guild: (id) => api(`/api/guilds/${id}`),
  createGuild: async (data) => {
    const result = await post("/api/guilds", data);
    checkAchievements();
    return result;
  },
  updateGuild: (id, data) => patch(`/api/guilds/${id}`, data),
  deleteGuild: (id) => del(`/api/guilds/${id}`),
  joinGuild: (id) => post(`/api/guilds/${id}/join`),
  leaveGuild: (id) => post(`/api/guilds/${id}/leave`),
  cancelGuildRequest: (id) => del(`/api/guilds/${id}/request`),
  removeMember: (id, accountId) => del(`/api/guilds/${id}/members/${accountId}`),
  invite: (id, username) => post(`/api/guilds/${id}/invites`, { username }),
  acceptRequest: (id, requestId) => post(`/api/guilds/${id}/requests/${requestId}/accept`),
  declineRequest: (id, requestId) => del(`/api/guilds/${id}/requests/${requestId}`),

  myInvites: () => api("/api/guilds/invites"),
  acceptInvite: (requestId) => post(`/api/guilds/invites/${requestId}/accept`),
  declineInvite: (requestId) => del(`/api/guilds/invites/${requestId}`),

  mural: () => api("/api/guilds/mural"),
  createPost: (guildId, { kind, title, type, difficulty, category, goal, deadline }) =>
    post(`/api/guilds/${guildId}/posts`, {
      kind,
      title,
      missionType: kind === "GROUP" ? "HABITO" : toApiEnum(type),
      difficulty: toApiEnum(difficulty),
      areaSlug: category,
      goal: kind === "GROUP" ? Number(goal) : null,
      deadline: kind === "GROUP" ? deadline : null,
    }),
  deletePost: (postId) => del(`/api/guilds/posts/${postId}`),

  // Adota a missão do mural ou entra na missão em grupo (a missão aparece na lista do jogador)
  joinPost: async (postId) => {
    const result = await post(`/api/guilds/posts/${postId}/join`);
    await loadMissions();
    return result;
  },

  // Registra a missão em grupo de hoje: rende o XP normal e, ao bater a meta, o bônus para quem participou
  registerPost: async (postId) => {
    const result = await post(`/api/guilds/posts/${postId}/register`);
    applyAccount(result.account);
    await loadMissions();
    if (result.completion?.leveledUp) emitGameEvent({ type: "levelup", level: result.account.level });
    if (result.goalReached) {
      emitGameEvent({ type: "groupGoal", title: result.post.title, xp: result.bonusXp, gold: result.bonusGold });
    }
    checkAchievements();
    return result;
  },
};

// Confere as conquistas e avisa as que acabaram de ser desbloqueadas
export async function checkAchievements() {
  try {
    const result = await post("/api/achievements/check");
    result.newlyUnlocked.forEach((achievement) => emitGameEvent({ type: "achievement", title: achievement.title }));
    return result.achievements;
  } catch {
    return null;
  }
}
