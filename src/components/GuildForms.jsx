import { useState } from "react";
import { Modal } from "./Modal";
import styles from "./MissionModal.module.css";
import { Social } from "../api/social";
import { useAreas } from "../hooks/useAreas";
import { OTHER_AREA } from "../data/areas";
import { DIFFICULTIES, DIFFICULTY_ORDER, MISSION_TYPES, TYPE_ORDER } from "../data/missions";
import { dayKey } from "../manager/MissionManager";

const TONES = [
  { key: "purple", label: "Roxo" },
  { key: "green", label: "Verde" },
  { key: "gold", label: "Dourado" },
  { key: "blue", label: "Azul" },
  { key: "red", label: "Vermelho" },
  { key: "orange", label: "Laranja" },
];

function Options({ legend, name, value, options, onChange, hint }) {
  return (
    <fieldset className="field">
      <legend className={`field-label ${styles.legend}`}>{legend}</legend>
      <div className={styles.options}>
        {options.map((option) => {
          const selected = value === option.key;
          return (
            <label key={option.key} className={`${styles.option} ${selected ? styles.selected : ""}`}>
              <input type="radio" name={name} value={option.key} checked={selected} onChange={() => onChange(option.key)} className="sr-only" />
              <span className={styles.optionName}>{option.label}</span>
              {option.note && <span className={styles.optionReward}>{option.note}</span>}
            </label>
          );
        })}
      </div>
      {hint && <p className={styles.hint}>{hint}</p>}
    </fieldset>
  );
}

// Criar ou editar uma guilda
export function GuildFormDialog({ guild, onClose, onSaved }) {
  const editing = Boolean(guild);
  const [values, setValues] = useState({
    name: guild?.name ?? "",
    description: guild?.description ?? "",
    tone: guild?.tone ?? "purple",
    open: guild?.open ?? true,
  });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const set = (key) => (value) => setValues((prev) => ({ ...prev, [key]: value }));

  async function submit(event) {
    event.preventDefault();
    if (values.name.trim().length < 3) {
      setError("O nome da guilda precisa ter pelo menos 3 letras.");
      return;
    }
    setBusy(true);
    try {
      const data = { ...values, name: values.name.trim(), description: values.description.trim() };
      const result = editing ? await Social.updateGuild(guild.idGuild, data) : await Social.createGuild(data);
      onSaved(result);
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <Modal id="guilda-form" title={editing ? "Editar guilda" : "Nova guilda"} onClose={onClose}>
      <form className={styles.form} onSubmit={submit} noValidate>
        <div className="field">
          <label htmlFor="g-nome" className="field-label">Nome da guilda</label>
          <input id="g-nome" className="px-input" maxLength={40} autoFocus value={values.name} onChange={(e) => set("name")(e.target.value)} placeholder="Ex: Leitores Noturnos" />
        </div>
        <div className="field">
          <label htmlFor="g-desc" className="field-label">Descrição (opcional)</label>
          <input id="g-desc" className="px-input" maxLength={200} value={values.description} onChange={(e) => set("description")(e.target.value)} placeholder="Ex: Um capítulo por noite, juntos." />
        </div>
        <Options legend="Cor do estandarte" name="tone" value={values.tone} onChange={set("tone")} options={TONES} />
        <Options
          legend="Quem pode entrar"
          name="open"
          value={values.open ? "open" : "closed"}
          onChange={(key) => set("open")(key === "open")}
          options={[
            { key: "open", label: "Qualquer pessoa" },
            { key: "closed", label: "Com aprovação" },
          ]}
          hint={values.open ? "Quem quiser entra direto, enquanto houver vagas." : "Quem quiser entrar envia um pedido, e você aprova ou recusa."}
        />
        {error && <p role="alert" className="field-error">{error}</p>}
        <div className={styles.actions}>
          <button type="button" className="btn" onClick={onClose}>Cancelar</button>
          <button type="submit" className="btn btn-primary" disabled={busy}>{editing ? "Salvar" : "Criar guilda"}</button>
        </div>
      </form>
    </Modal>
  );
}

// Publicar no mural: missão para adotar ou (só quem lidera) missão em grupo
export function PostFormDialog({ guildId, isLeader, onClose, onSaved }) {
  const areas = useAreas();
  const categories = [...areas, OTHER_AREA];
  const [values, setValues] = useState(() => ({
    kind: "SHARED",
    title: "",
    type: "diaria",
    difficulty: "novato",
    category: categories[0]?.value ?? OTHER_AREA.value,
    goal: 10,
    deadline: dayKey(new Date(Date.now() + 7 * 86400000)),
  }));
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const set = (key) => (value) => setValues((prev) => ({ ...prev, [key]: value }));
  const group = values.kind === "GROUP";

  async function submit(event) {
    event.preventDefault();
    if (values.title.trim().length < 3) {
      setError("Dê um nome com pelo menos 3 letras para a missão.");
      return;
    }
    setBusy(true);
    try {
      onSaved(await Social.createPost(guildId, { ...values, title: values.title.trim() }));
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <Modal id="post-form" title="Publicar no mural" onClose={onClose}>
      <form className={styles.form} onSubmit={submit} noValidate>
        {isLeader && (
          <Options
            legend="Tipo de publicação"
            name="kind"
            value={values.kind}
            onChange={set("kind")}
            options={[
              { key: "SHARED", label: "Para adotar" },
              { key: "GROUP", label: "Em grupo" },
            ]}
            hint={group
              ? "Todos registram a mesma missão, uma vez por dia. Se a guilda bater a meta até o prazo, quem participou ganha um bônus com o XP e o ouro da dificuldade. Se não bater, ninguém perde nada."
              : "Cada pessoa que adotar recebe uma cópia da missão na própria lista."}
          />
        )}
        <div className="field">
          <label htmlFor="p-nome" className="field-label">Nome da missão</label>
          <input id="p-nome" className="px-input" maxLength={100} autoFocus value={values.title} onChange={(e) => set("title")(e.target.value)} placeholder={group ? "Ex: Treinar 30 minutos" : "Ex: Ler 10 páginas"} />
        </div>
        {!group && (
          <Options legend="Tipo" name="type" value={values.type} onChange={set("type")}
            options={TYPE_ORDER.map((key) => ({ key, label: MISSION_TYPES[key].label }))} hint={MISSION_TYPES[values.type].hint} />
        )}
        <Options legend="Dificuldade" name="difficulty" value={values.difficulty} onChange={set("difficulty")}
          options={DIFFICULTY_ORDER.map((key) => ({ key, label: DIFFICULTIES[key].label, note: `+${DIFFICULTIES[key].xp} XP, +${DIFFICULTIES[key].gold} G` }))} />
        <div className={styles.row}>
          <div className="field">
            <label htmlFor="p-area" className="field-label">Área da vida</label>
            <select id="p-area" className="px-input" value={values.category} onChange={(e) => set("category")(e.target.value)}>
              {categories.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}
            </select>
          </div>
          {group && (
            <>
              <div className="field">
                <label htmlFor="p-meta" className="field-label">Meta de registros</label>
                <input id="p-meta" type="number" min={2} max={1000} className="px-input" value={values.goal} onChange={(e) => set("goal")(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="p-prazo" className="field-label">Prazo</label>
                <input id="p-prazo" type="date" min={dayKey()} className="px-input" value={values.deadline} onChange={(e) => set("deadline")(e.target.value)} />
              </div>
            </>
          )}
        </div>
        <p className={styles.hint}>Se alguém não tiver a área escolhida, a missão vai para Outros.</p>
        {error && <p role="alert" className="field-error">{error}</p>}
        <div className={styles.actions}>
          <button type="button" className="btn" onClick={onClose}>Cancelar</button>
          <button type="submit" className="btn btn-primary" disabled={busy}>Publicar</button>
        </div>
      </form>
    </Modal>
  );
}
