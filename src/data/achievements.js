// Conquistas da Taverna. Os mesmos códigos e textos do backend (enum Achievement);
// quem decide se foram desbloqueadas é o backend, a partir do progresso real.
export const ACHIEVEMENTS = {
  primeira: { title: "Primeira missão", description: "Cumpriu a primeira missão." },
  semana: { title: "Semana cheia", description: "7 dias seguidos cumprindo missões." },
  mes: { title: "Mês de ferro", description: "30 dias seguidos cumprindo missões." },
  cem: { title: "Cem missões", description: "Cumpriu 100 missões." },
  rico: { title: "Bolsa pesada", description: "Juntou 1.000 de ouro." },
  guilda: { title: "Fundador", description: "Criou uma guilda." },
  estudos: { title: "Rato de biblioteca", description: "50 missões de Estudos." },
  saude: { title: "Corpo são", description: "50 missões de Saúde." },
};

const CLASS_LABELS = { GUERREIRO: "Guerreiro", MAGO: "Mago", LADINO: "Ladino" };

export const classLabel = (value) => CLASS_LABELS[value] ?? value ?? "";

export const days = (n) => `${n} ${n === 1 ? "dia" : "dias"}`;
