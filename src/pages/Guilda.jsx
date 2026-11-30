import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import styles from "./Guilda.module.css";
import { Social } from "../api/social";
import { reportError } from "../api/client";
import { useApiData } from "../hooks/useApiData";
import { classLabel } from "../data/achievements";
import { Avatar } from "../components/Avatar";
import { ShieldIcon } from "../components/PixelIcons";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { GuildFormDialog, PostFormDialog } from "../components/GuildForms";
import { GuildPostCard } from "../components/GuildPostCard";
import { EmptyState } from "../components/EmptyState";

const profilePath = (username) => `/jogador/${encodeURIComponent(username)}`;

function Person({ player, note, children }) {
  return (
    <li className={styles.person}>
      <Link to={profilePath(player.username)} className={styles.personLink}>
        <span className={`slot ${styles.portrait}`}><Avatar equipped={player.equipped} size={36} /></span>
        <span className={styles.personText}>
          <span className={styles.personName}>{player.username}{player.me && <span className={styles.you}> (você)</span>}</span>
          <span className={styles.personNote}>{note ?? `${classLabel(player.classPlayer)} de nível ${player.level}`}</span>
        </span>
      </Link>
      {children && <span className={styles.personActions}>{children}</span>}
    </li>
  );
}

export default function Guilda() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { status, data, error, reload, setData } = useApiData(() => Social.guild(id), [id]);
  const [editing, setEditing] = useState(false);
  const [posting, setPosting] = useState(false);
  const [confirm, setConfirm] = useState(null);
  const [inviteName, setInviteName] = useState("");
  const [inviteMessage, setInviteMessage] = useState("");

  async function act(action) {
    try {
      const result = await action();
      if (result?.guild) setData(result);
      else reload();
    } catch (err) {
      reportError(err);
    }
  }

  async function invite(event) {
    event.preventDefault();
    setInviteMessage("");
    try {
      setData(await Social.invite(id, inviteName.trim()));
      setInviteMessage(`Convite enviado para ${inviteName.trim()}.`);
      setInviteName("");
    } catch (err) {
      setInviteMessage(err.message);
    }
  }

  if (status === "loading") return <div className="page"><p className="lead" role="status">Carregando a guilda...</p></div>;
  if (!data) {
    return (
      <div className="page">
        <h1 className="title">Guilda não encontrada</h1>
        <p className="lead">{error || "Esta guilda não existe mais."}</p>
        <p><Link to="/tavern" className="btn btn-outline">Voltar à Taverna</Link></p>
      </div>
    );
  }

  const { guild, members, requests, invites, posts } = data;
  const leader = guild.myStatus === "LEADER";
  const member = leader || guild.myStatus === "MEMBER";
  const tone = { "--cloth": `var(--tone-${guild.tone}-bg)`, "--cloth-line": `var(--tone-${guild.tone}-line)`, "--cloth-ink": `var(--tone-${guild.tone})` };

  return (
    <div className={`page ${styles.page}`}>
      <section className={`frame ${styles.head}`} style={tone}>
        <span className={styles.emblem}><ShieldIcon size={64} /></span>
        <div className={styles.headText}>
          <p className="eyebrow">{guild.open ? "Guilda aberta" : "Guilda com aprovação"}, {guild.members} de {guild.capacity} vagas</p>
          <h1 className="title">{guild.name}</h1>
          <p className={styles.lead}>
            {guild.description ? `${guild.description} ` : ""}Liderada por <Link to={profilePath(guild.leader)}>{guild.leader}</Link>.
          </p>
          <div className={styles.headActions}>
            {leader && <button type="button" className="btn btn-outline" onClick={() => setEditing(true)}>Editar guilda</button>}
            {leader && <button type="button" className="btn" onClick={() => setConfirm("delete")}>Desfazer guilda</button>}
            {!leader && member && <button type="button" className="btn" onClick={() => setConfirm("leave")}>Sair da guilda</button>}
            {!member && guild.myStatus === "NONE" && guild.members < guild.capacity && (
              <button type="button" className="btn btn-primary" onClick={() => act(() => Social.joinGuild(id))}>{guild.open ? "Entrar" : "Pedir para entrar"}</button>
            )}
            {guild.myStatus === "INVITED" && <button type="button" className="btn btn-primary" onClick={() => act(() => Social.joinGuild(id))}>Aceitar convite</button>}
            {guild.myStatus === "REQUESTED" && <button type="button" className="btn" onClick={() => act(() => Social.cancelGuildRequest(id))}>Cancelar pedido</button>}
            <Link to="/tavern" className="btn">Voltar à Taverna</Link>
          </div>
        </div>
      </section>

      <div className={styles.columns}>
        <section className={styles.mural} aria-labelledby="mural-titulo">
          <div className={styles.sectionHead}>
            <h2 id="mural-titulo" className="h2">Mural de missões</h2>
            {member && <button type="button" className="btn btn-primary btn-sm" onClick={() => setPosting(true)}>+ Publicar</button>}
          </div>
          {!member ? (
            <p className="empty">O mural só aparece para quem faz parte da guilda.</p>
          ) : posts.length === 0 ? (
            <EmptyState art="quadro">
              Nada no mural ainda. Publique uma missão para os outros adotarem{leader ? " ou crie uma missão em grupo com meta e prazo" : ""}.
            </EmptyState>
          ) : (
            <div className={styles.posts}>
              {posts.map((post) => <GuildPostCard key={post.idGuildPost} post={post} onChange={reload} />)}
            </div>
          )}
        </section>

        <aside className={styles.side}>
          {leader && requests.length > 0 && (
            <section className={`panel ${styles.box}`}>
              <h2 className="h2">Pedidos para entrar</h2>
              <ul className={styles.people}>
                {requests.map((request) => (
                  <Person key={request.idGuildRequest} player={request.player}>
                    <button type="button" className="btn btn-sm btn-primary" onClick={() => act(() => Social.acceptRequest(id, request.idGuildRequest))}>Aceitar</button>
                    <button type="button" className="btn btn-sm" onClick={() => act(() => Social.declineRequest(id, request.idGuildRequest))}>Recusar</button>
                  </Person>
                ))}
              </ul>
            </section>
          )}

          {leader && (
            <section className={`panel ${styles.box}`}>
              <h2 className="h2">Convidar</h2>
              <form className={styles.inviteForm} onSubmit={invite}>
                <label htmlFor="convite-nome" className="sr-only">Nome do jogador</label>
                <input id="convite-nome" className="px-input" placeholder="Nome do jogador" value={inviteName} onChange={(e) => setInviteName(e.target.value)} />
                <button type="submit" className="btn btn-sm btn-primary" disabled={!inviteName.trim()}>Convidar</button>
              </form>
              {inviteMessage && <p role="status" className={styles.note}>{inviteMessage}</p>}
              {invites.length > 0 && (
                <ul className={styles.people}>
                  {invites.map((pending) => (
                    <Person key={pending.idGuildRequest} player={pending.player} note="Convite enviado">
                      <button type="button" className="btn btn-sm" onClick={() => act(() => Social.declineRequest(id, pending.idGuildRequest))}>Cancelar</button>
                    </Person>
                  ))}
                </ul>
              )}
            </section>
          )}

          <section className={`panel ${styles.box}`}>
            <h2 className="h2">Membros <span className="meta">{members.length} de {guild.capacity}</span></h2>
            <ul className={styles.people}>
              {members.map((entry) => (
                <Person key={entry.player.idAccount} player={entry.player} note={entry.leader ? "Líder" : undefined}>
                  {leader && !entry.leader && (
                    <button type="button" className="btn btn-sm" onClick={() => setConfirm({ remove: entry.player })}>Remover</button>
                  )}
                </Person>
              ))}
            </ul>
          </section>
        </aside>
      </div>

      {editing && <GuildFormDialog guild={guild} onClose={() => setEditing(false)} onSaved={(result) => { setData(result); setEditing(false); }} />}
      {posting && <PostFormDialog guildId={guild.idGuild} isLeader={leader} onClose={() => setPosting(false)} onSaved={() => { setPosting(false); reload(); }} />}

      <ConfirmDialog
        open={Boolean(confirm)}
        danger
        title={confirm === "delete" ? "Desfazer a guilda?" : confirm === "leave" ? "Sair da guilda?" : "Remover da guilda?"}
        confirmLabel={confirm === "delete" ? "Desfazer guilda" : confirm === "leave" ? "Sair" : "Remover"}
        onCancel={() => setConfirm(null)}
        onConfirm={async () => {
          const current = confirm;
          setConfirm(null);
          try {
            if (current === "delete") {
              await Social.deleteGuild(id);
              navigate("/tavern");
            } else if (current === "leave") {
              await Social.leaveGuild(id);
              navigate("/tavern");
            } else {
              setData(await Social.removeMember(id, current.remove.idAccount));
            }
          } catch (err) {
            reportError(err);
          }
        }}
      >
        {confirm === "delete" && <p>Todos os membros saem e o mural é apagado. As missões adotadas continuam na lista de cada pessoa. Não dá para desfazer.</p>}
        {confirm === "leave" && <p>Você deixa de ver o mural desta guilda. As missões que você adotou continuam na sua lista.</p>}
        {confirm?.remove && <p>{confirm.remove.username} deixa de fazer parte da guilda.</p>}
      </ConfirmDialog>
    </div>
  );
}
