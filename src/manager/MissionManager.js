import { api } from "../api/client";
import { applyAccount, getState, loadMissions } from "../store/gameStore";
import { checkAchievements } from "../api/social";

/*
 * Missões (quests) e o que aconteceu com elas (accomplish), pela API do backend.
 * As regras de XP, ouro, castigo, nível e morte ficam no backend; aqui só lemos o estado
 * carregado na store e mandamos as ações.
 *
 * Modelo usado pelas telas:
 *   missão:    { id, title, type: 'habito'|'diaria'|'afazer', difficulty: 'novato'|'veterano'|'lendario',
 *                category (slug da área), dueDate?, createdAt, status: 'pending'|'completed' (afazeres) }
 *   histórico: { id, missionId, title, category, type, kind: 'done'|'miss', xp, gold, hp, at }
 */

function emitGameEvent(detail) {
    window.dispatchEvent(new CustomEvent('gameEvent', { detail }));
}

function startOfDay(date) {
    const d = new Date(date);
    d.setHours(0, 0, 0, 0);
    return d;
}

function addDays(date, amount) {
    const d = startOfDay(date);
    d.setDate(d.getDate() + amount);
    return d;
}

function startOfWeek(date = new Date()) {
    const d = startOfDay(date);
    return addDays(d, -d.getDay());
}

// Dia local no formato AAAA-MM-DD
export function dayKey(date = new Date()) {
    const d = new Date(date);
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${month}-${day}`;
}

const toApiEnum = (value) => value?.normalize('NFD').replace(/[̀-ͯ]/g, '').toUpperCase();

function questBody({ title, type, difficulty, category, dueDate }) {
    return {
        title,
        missionType: toApiEnum(type),
        difficulty: toApiEnum(difficulty),
        areaSlug: category,
        dueDate: type === 'afazer' && dueDate ? dueDate : null,
    };
}

export const MissionManager = {

    getPlayerState: () => getState().player,

    getMissions: () => getState().missions,

    getHistory: () => getState().history,

    createMission: async (data) => {
        await api('/api/quests', { method: 'POST', body: questBody(data) });
        await loadMissions();
    },

    updateMission: async (missionId, data) => {
        const body = questBody(data);
        await api(`/api/quests/${missionId}`, { method: 'PATCH', body: { ...body, clearDueDate: !body.dueDate } });
        await loadMissions();
    },

    deleteMission: async (missionId) => {
        await api(`/api/quests/${missionId}`, { method: 'DELETE' });
        await loadMissions();
    },

    // Quantas vezes a missão foi feita hoje (hábitos podem ser feitos várias vezes)
    timesDoneToday: (mission) => {
        const today = dayKey();
        return getState().history
            .filter((h) => h.kind === 'done' && h.missionId === mission.id && dayKey(h.at) === today).length;
    },

    isDoneToday: (mission) => {
        if (mission.type === 'afazer') return mission.status === 'completed';
        return MissionManager.timesDoneToday(mission) > 0;
    },

    // Cumpre a missão. A recompensa (com bônus de classe e subida de nível) é calculada pelo backend.
    completeMission: async (missionId) => {
        const result = await api(`/api/accomplish/quests/${missionId}/complete`, { method: 'POST' });
        applyAccount(result.account);
        await loadMissions();
        if (result.leveledUp) emitGameEvent({ type: 'levelup', level: result.account.level });
        const entry = getState().history.find((h) => h.id === result.accomplish.idAccomplish);
        // Avisa a interface (o aviso com "Desfazer" escuta este evento)
        if (entry) window.dispatchEvent(new CustomEvent('missionCompleted', { detail: entry }));
        checkAchievements();
        return entry ?? null;
    },

    // Desfaz uma missão cumprida por engano (o backend devolve XP, ouro e, se preciso, o nível)
    undoCompletion: async (entryId) => {
        const result = await api(`/api/accomplish/${entryId}/undo`, { method: 'POST' });
        applyAccount(result.account);
        await loadMissions();
        return true;
    },

    // -----------------------------------------
    // ESTATÍSTICAS (derivadas do histórico carregado)
    // -----------------------------------------
    getStreak: () => {
        const days = new Set(
            getState().history
                .filter((h) => h.kind === 'done')
                .map((h) => startOfDay(h.at).getTime())
        );
        const has = (date) => days.has(date.getTime());
        const today = startOfDay(new Date());

        let cursor = has(today) ? today : addDays(today, -1);
        let current = 0;
        while (has(cursor)) {
            current += 1;
            cursor = addDays(cursor, -1);
        }

        let record = 0;
        days.forEach((time) => {
            if (has(addDays(time, -1))) return;
            let run = 0;
            let day = new Date(time);
            while (has(day)) {
                run += 1;
                day = addDays(day, 1);
            }
            record = Math.max(record, run);
        });

        const week = Array.from({ length: 7 }, (_, i) => {
            const day = addDays(startOfWeek(), i);
            return { done: has(day), today: day.getTime() === today.getTime() };
        });

        return { current, record, week };
    },

    // XP por dia da semana atual e total da semana anterior
    getWeeklyXp: (category = null) => {
        const start = startOfWeek();
        const previousStart = addDays(start, -7);
        const days = Array(7).fill(0);
        let previous = 0;

        getState().history
            .filter((h) => h.kind === 'done' && (!category || h.category === category))
            .forEach((h) => {
                const day = startOfDay(h.at);
                if (day >= start) {
                    const index = Math.round((day - start) / 86400000);
                    if (index < 7) days[index] += h.xp || 0;
                } else if (day >= previousStart) {
                    previous += h.xp || 0;
                }
            });

        return { days, total: days.reduce((a, b) => a + b, 0), previous };
    },

    // Castigo das diárias (roda ao abrir o app): o backend soma os dias perdidos (até 7) e aplica o dano.
    checkFailedDailies: async () => {
        const result = await api('/api/accomplish/check-failed', { method: 'POST' });
        if (result.failedQuestsCount === 0) return;
        applyAccount(result.account);
        await loadMissions();
        if (result.died) {
            emitGameEvent({ type: 'death', amount: result.damageTaken, level: result.newLevel, levelLost: result.levelLost });
        } else if (result.damageTaken === 0) {
            // Os escudos seguraram todas as diárias esquecidas: só avisa, sem a animação de dano
            emitGameEvent({ type: 'shield', count: result.shieldsUsed });
        } else {
            emitGameEvent({ type: 'damage', amount: result.damageTaken, missed: result.failedQuestsCount, shieldsUsed: result.shieldsUsed });
        }
    },
};
