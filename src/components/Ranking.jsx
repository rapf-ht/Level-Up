import { useState } from "react";
import { Link } from "react-router-dom";
import styles from "./Ranking.module.css";
import { Social } from "../api/social";
import { useApiData } from "../hooks/useApiData";
import { classLabel } from "../data/achievements";
import { Avatar } from "./Avatar";

const SCOPES = [
  { key: "global", label: "Todos" },
  { key: "amigos", label: "Amigos" },
];

// Ranking da Taverna: XP ganho na semana (de domingo até hoje)
export function Ranking() {
  const [scope, setScope] = useState("global");
  const { status, data: players, error } = useApiData(() => Social.ranking(scope), [scope]);

  return (
    <section aria-label="Ranking" className={`panel ${styles.ranking}`}>
      <div className={styles.head}>
        <div>
          <h2 className="h2">Mais XP na semana</h2>
          <p className={styles.note}>Conta o XP ganho desde domingo. Toda semana, a disputa recomeça.</p>
        </div>
        <div role="radiogroup" aria-label="Quem aparece no ranking" className={styles.scopes}>
          {SCOPES.map((item) => (
            <button
              key={item.key}
              type="button"
              role="radio"
              aria-checked={scope === item.key}
              className={`${styles.scope} ${scope === item.key ? styles.scopeOn : ""}`}
              onClick={() => setScope(item.key)}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>

      {status === "loading" && <p className="lead" role="status">Carregando o ranking...</p>}
      {status === "error" && <p role="alert" className="field-error">{error}</p>}
      {players && players.length <= 1 && scope === "amigos" && (
        <p className="empty">Adicione amigos na aba Amigos para disputar com eles aqui.</p>
      )}

      {players && (
        <ol className={styles.list}>
          {players.map((player, index) => (
            <li key={player.idAccount} className={`${styles.row} ${player.me ? styles.me : ""}`}>
              <span className={`${styles.place} ${styles[`place${index + 1}`] ?? ""}`}>{index + 1}</span>
              <span className={`slot ${styles.portrait}`}>
                <Avatar equipped={player.equipped} size={40} />
              </span>
              <span className={styles.who}>
                <Link to={`/jogador/${encodeURIComponent(player.username)}`} className={styles.name}>
                  {player.username}{player.me && <span className={styles.you}> (você)</span>}
                </Link>
                <span className={styles.detail}>{classLabel(player.classPlayer)} de nível {player.level}</span>
              </span>
              <span className={styles.xp}>{player.weeklyXp.toLocaleString("pt-BR")} XP</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}
