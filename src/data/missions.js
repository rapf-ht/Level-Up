// Tipos de missão (Análise: Hábitos, Diárias e Afazeres) e níveis de dificuldade.

export const MISSION_TYPES = {
  habito: {
    label: "Hábito",
    plural: "Hábitos",
    badge: "badge-habito",
    hint: "Algo que você quer fazer com mais frequência. Registre sempre que fizer; a primeira vez de cada dia rende XP e ouro. Não há prazo nem penalidade.",
  },
  diaria: {
    label: "Diária",
    plural: "Diárias",
    badge: "badge-diaria",
    hint: "Aparece todos os dias. Cumpri-la mantém sua sequência; esquecê-la custa HP.",
  },
  afazer: {
    label: "Afazer",
    plural: "Afazeres",
    badge: "badge-afazer",
    hint: "Uma tarefa feita uma única vez. O prazo é opcional.",
  },
};

// Igual ao backend (AccomplishService.HABIT_DAILY_REWARD_LIMIT): registros de um hábito que rendem recompensa por dia
export const HABIT_DAILY_REWARD_LIMIT = 1;

export const TYPE_ORDER = ["habito", "diaria", "afazer"];

// Mesmos nomes e valores do backend (enum QuestDifficulty): XP, ouro e HP perdido por diária esquecida.
export const DIFFICULTIES = {
  novato: { label: "Novato", xp: 10, gold: 5, hpLoss: 10 },
  veterano: { label: "Veterano", xp: 30, gold: 15, hpLoss: 15 },
  lendario: { label: "Lendário", xp: 100, gold: 50, hpLoss: 25 },
};

export const DIFFICULTY_ORDER = ["novato", "veterano", "lendario"];

// Bônus de classe (iguais ao backend): Mago +20% de XP em Estudos, Ladino +20% de ouro,
// Guerreiro leva 20% menos dano das diárias esquecidas.
export const CLASS_BONUS = 1.2;
export const WARRIOR_DAMAGE = 0.8;
