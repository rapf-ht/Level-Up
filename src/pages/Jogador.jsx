import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import styles from "./Jogador.module.css";
import { Social } from "../api/social";
import { reportError } from "../api/client";
import { useApiData } from "../hooks/useApiData";
import { ACHIEVEMENTS, classLabel, days } from "../data/achievements";
import { LockIcon, MedalIcon } from "../components/PixelIcons";
import { Avatar } from "../components/Avatar";

function FriendButton({ profile, onChange }) {
  const [busy, setBusy] = useState(false);
  const username = profile.player.username;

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

  switch (profile.friendship) {
    case "ME":
      return <Link to="/inventario" className="btn btn-outline">Abrir meu inventário</Link>;
    case "FRIENDS":
      return (
        <button type="button" className="btn btn-outline" disabled={busy} onClick={() => run(() => Social.removeFriend(profile.friendshipId))}>
          Desfazer amizade
        </button>
      );
    case "SENT":
      return (
        <button type="button" className="btn btn-outline" disabled={busy} onClick={() => run(() => Social.removeFriend(profile.friendshipId))}>
          Cancelar pedido de amizade
        </button>
      );
    case "RECEIVED":
      return (
        <>
          <button type="button" className="btn btn-primary" disabled={busy} onClick={() => run(() => Social.acceptFriend(profile.friendshipId))}>
            Aceitar pedido de amizade
          </button>
          <button type="button" className="btn" disabled={busy} onClick={() => run(() => Social.removeFriend(profile.friendshipId))}>
            Recusar
          </button>
        </>
      );
    default:
      return (
        <button type="button" className="btn btn-outline" disabled={busy} onClick={() => run(() => Social.requestFriend(username))}>
          Adicionar amigo
        </button>
      );
  }
}

export default function Jogador() {
  const { id } = useParams();
  const { status, data: profile, error, reload } = useApiData(() => Social.profile(id), [id]);

  if (status === "loading") {
    return <div className="page"><p className="lead" role="status">Carregando o perfil...</p></div>;
  }

  if (!profile) {
    return (
      <div className="page">
        <h1 className="title">Jogador não encontrado</h1>
        <p className="lead">{error || `Ninguém com o nome ${id} passou pela Taverna.`} Confira o nome ou volte ao ranking.</p>
        <p><Link to="/tavern?aba=ranking" className="btn btn-outline">Ver ranking</Link></p>
      </div>
    );
  }

  const player = profile.player;
  const earned = new Set(profile.achievements);
  const guilds = profile.guilds;

  return (
    <div className={`page ${styles.page}`}>
      <section className={`frame ${styles.card}`}>
        <div className={styles.stage}>
          <Avatar equipped={player.equipped} size={200} label={`Personagem de ${player.username}`} />
        </div>
        <div className={styles.info}>
          <p className="eyebrow">{classLabel(player.classPlayer)} de nível {player.level}</p>
          <h1 className="title">{player.username}</h1>
          <p className={styles.summary}>
            {profile.rank > 0 ? `${profile.rank}º lugar no ranking da semana, com ${player.weeklyXp.toLocaleString("pt-BR")} XP. ` : ""}
            Já cumpriu {profile.completed} {profile.completed === 1 ? "missão" : "missões"}
            {player.streak > 0 ? ` e está há ${days(player.streak)} seguidos cumprindo missões` : ""}.
            {profile.recordStreak > 1 ? ` O recorde é de ${days(profile.recordStreak)}.` : ""}
            {guilds.length === 0 ? " Ainda não entrou em nenhuma guilda." : ` Faz parte de ${guilds.join(", ")}.`}
          </p>
          <div className={styles.actions}>
            <FriendButton profile={profile} onChange={reload} />
            <Link to="/tavern?aba=ranking" className="btn">Voltar ao ranking</Link>
          </div>
        </div>
      </section>

      <section className={`panel ${styles.trophies}`}>
        <div className={styles.trophiesHead}>
          <h2 className="h2">Conquistas</h2>
          <span className="meta">{earned.size} de {Object.keys(ACHIEVEMENTS).length}</span>
        </div>
        <ul className={styles.trophyGrid}>
          {Object.entries(ACHIEVEMENTS).map(([key, achievement]) => {
            const has = earned.has(key);
            return (
              <li key={key} className={`${styles.trophy} ${has ? "" : styles.locked}`}>
                <span className={`slot ${has ? "" : "slot-empty"} ${styles.medal}`} data-equipped={has ? "true" : undefined}>
                  {has ? <MedalIcon size={28} /> : <LockIcon size={20} />}
                </span>
                <span className={styles.trophyText}>
                  <span className={styles.trophyName}>{achievement.title}</span>
                  <span className={styles.trophyNote}>{has ? achievement.description : `Ainda não desbloqueada. ${achievement.description}`}</span>
                </span>
              </li>
            );
          })}
        </ul>
      </section>
    </div>
  );
}
