import { useState } from "react";
import { Link } from "react-router-dom";
import styles from "./GuildPostCard.module.css";
import { Social, toKey } from "../api/social";
import { reportError } from "../api/client";
import { DIFFICULTIES, MISSION_TYPES } from "../data/missions";
import { PixelBar } from "./PixelBar";

const dateLabel = (value) => new Date(`${value}T12:00:00`).toLocaleDateString("pt-BR", { day: "numeric", month: "long" });

function daysLeft(deadline) {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const end = new Date(`${deadline}T00:00:00`);
  return Math.round((end - today) / 86400000);
}

// Publicação do mural: missão para adotar ou missão em grupo com meta e prazo
export function GuildPostCard({ post, onChange, showGuild = false }) {
  const [busy, setBusy] = useState(false);
  const difficulty = DIFFICULTIES[toKey(post.difficulty)];
  const type = MISSION_TYPES[toKey(post.missionType)];
  const group = post.kind === "GROUP";

  async function run(action) {
    setBusy(true);
    try {
      await action();
      await onChange();
    } catch (error) {
      reportError(error);
    } finally {
      setBusy(false);
    }
  }

  const left = group ? daysLeft(post.deadline) : 0;
  const statusText = !group ? null
    : post.status === "DONE" ? "Meta batida! O bônus já foi entregue a quem participou."
    : post.status === "EXPIRED" ? "O prazo acabou antes da meta. Ninguém perdeu nada."
    : left === 0 ? "Último dia para registrar."
    : `Faltam ${left} ${left === 1 ? "dia" : "dias"}, até ${dateLabel(post.deadline)}.`;

  return (
    <article className={`panel ${styles.card}`}>
      <div className={styles.top}>
        <span className={`badge ${group ? styles.groupBadge : type?.badge ?? ""}`}>{group ? "Em grupo" : type?.label}</span>
        {difficulty && <span className={styles.reward}>{difficulty.label}: +{difficulty.xp} XP, +{difficulty.gold} G</span>}
      </div>
      <h3 className={styles.title}>{post.title}</h3>
      <p className={styles.meta}>
        Publicada por <Link to={`/jogador/${encodeURIComponent(post.author)}`}>{post.author}</Link>
        {showGuild && <> em <Link to={`/guilda/${post.guildId}`}>{post.guildName}</Link></>}
      </p>

      {group ? (
        <div className={styles.progress}>
          <div className="bar-head">
            <span>Registros da guilda</span>
            <span>{post.progress} / {post.goal}</span>
          </div>
          <PixelBar kind={post.status === "DONE" ? "ok" : "xp"} value={post.progress} max={post.goal} />
          <p className={styles.status}>{statusText} {post.participants > 0 && `${post.participants} ${post.participants === 1 ? "pessoa participa" : "pessoas participam"}.`}</p>
        </div>
      ) : (
        <p className={styles.status}>
          {post.participants === 0 ? "Ninguém adotou ainda." : `${post.participants} ${post.participants === 1 ? "pessoa adotou" : "pessoas adotaram"}.`}
        </p>
      )}

      <div className={styles.actions}>
        {group && post.status === "OPEN" && (
          post.registeredToday
            ? <span className="badge badge-ok">Registrada hoje</span>
            : <button type="button" className="btn btn-sm btn-primary" disabled={busy} onClick={() => run(() => Social.registerPost(post.idGuildPost))}>Registrar hoje</button>
        )}
        {group && post.status !== "OPEN" && post.joined && <span className="badge badge-ok">Você participou</span>}
        {!group && (
          post.joined
            ? <span className="badge badge-ok">Na sua lista</span>
            : <button type="button" className="btn btn-sm btn-primary" disabled={busy} onClick={() => run(() => Social.joinPost(post.idGuildPost))}>Adotar missão</button>
        )}
        {post.canDelete && (
          <button type="button" className="btn btn-sm" disabled={busy} onClick={() => run(() => Social.deletePost(post.idGuildPost))}>Apagar</button>
        )}
      </div>
    </article>
  );
}
