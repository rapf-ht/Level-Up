import { useState } from "react";
import modal from "./MissionModal.module.css";
import styles from "./WelcomeModal.module.css";
import { applyStarterPack } from "../api/account";
import { useAreas } from "../hooks/useAreas";

// Áreas do pacote inicial (as padrão do jogo, menos "Outros")
const PACK_AREAS = ["saude", "estudos", "trabalho", "casa", "financas", "lazer"];
const BASE_COUNT = 3;
const PER_AREA = { leve: 1, completo: 3 };

const SIZES = [
  { key: "leve", label: "Leve", hint: "1 missão por área" },
  { key: "completo", label: "Completo", hint: "3 missões por área" },
];

// Aparece uma vez, na primeira entrada de uma conta nova. Só fecha respondendo ou escolhendo começar do zero.
export function WelcomeModal() {
  const areas = useAreas().filter((area) => PACK_AREAS.includes(area.value));
  const [chosen, setChosen] = useState([]);
  const [size, setSize] = useState("leve");
  const [sending, setSending] = useState(null);
  const [error, setError] = useState(null);

  const total = BASE_COUNT + chosen.length * PER_AREA[size];

  const toggle = (value) =>
    setChosen((list) => (list.includes(value) ? list.filter((v) => v !== value) : [...list, value]));

  async function send(skip) {
    setSending(skip ? "skip" : "start");
    setError(null);
    try {
      await applyStarterPack({ areas: chosen, complete: size === "completo", skip });
    } catch (e) {
      setError(e.message);
      setSending(null);
    }
  }

  return (
    <div className={modal.overlay}>
      <div role="dialog" aria-modal="true" aria-labelledby="welcome-title" aria-describedby="welcome-lead" className={modal.dialog}>
        <div>
          <h2 id="welcome-title" className={modal.title}>Boas-vindas ao Level Up!</h2>
          <p id="welcome-lead" className={styles.lead}>
            Vamos montar suas primeiras missões. Depois, dá para editar ou excluir qualquer uma delas.
          </p>
        </div>

        <fieldset className="field">
          <legend className={`field-label ${modal.legend}`}>Em quais áreas você quer evoluir?</legend>
          <div className={styles.areas}>
            {areas.map((area) => {
              const selected = chosen.includes(area.value);
              return (
                <label key={area.value} className={`${modal.option} ${styles.area} ${selected ? modal.selected : ""}`}>
                  <input type="checkbox" checked={selected} onChange={() => toggle(area.value)} className="sr-only" />
                  <span className="dot" style={{ "--area": area.color }} aria-hidden="true" />
                  <span className={modal.optionName}>{area.label}</span>
                </label>
              );
            })}
          </div>
          <p className={modal.hint}>Marque quantas quiser.</p>
        </fieldset>

        <fieldset className="field">
          <legend className={`field-label ${modal.legend}`}>Quanto você quer começar?</legend>
          <div className={styles.sizes}>
            {SIZES.map((item) => {
              const selected = size === item.key;
              return (
                <label key={item.key} className={`${modal.option} ${selected ? modal.selected : ""}`}>
                  <input type="radio" name="welcome-size" value={item.key} checked={selected} onChange={() => setSize(item.key)} className="sr-only" />
                  <span className={modal.optionName}>{item.label}</span>
                  <span className={modal.optionReward}>{item.hint}</span>
                </label>
              );
            })}
          </div>
        </fieldset>

        <p className={styles.summary} aria-live="polite">
          Você vai receber <strong>{total} missões</strong>: beber água, planejar o dia, uma visita ao Bazar
          {chosen.length > 0 ? " e as das áreas escolhidas." : ". Marque áreas para receber mais."}
        </p>

        {error && <p role="alert" className="field-error">{error}</p>}
        <div className={`${modal.actions} ${styles.actions}`}>
          <button type="button" className="btn" disabled={Boolean(sending)} onClick={() => send(true)}>
            {sending === "skip" ? "Um momento..." : "Prefiro começar do zero"}
          </button>
          <button type="button" className="btn btn-primary" disabled={Boolean(sending)} onClick={() => send(false)}>
            {sending === "start" ? "Criando missões..." : "Começar a jornada"}
          </button>
        </div>
      </div>
    </div>
  );
}
