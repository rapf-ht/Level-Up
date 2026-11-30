import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import styles from "./Tavern.module.css";
import { SearchIcon, ShieldIcon } from "../components/PixelIcons";
import { Ranking } from "../components/Ranking";
import { Avatar } from "../components/Avatar";
import { EmptyState } from "../components/EmptyState";
import { Modal } from "../components/Modal";
import { GuildFormDialog } from "../components/GuildForms";
import { GuildPostCard } from "../components/GuildPostCard";
import { Social } from "../api/social";
import { reportError } from "../api/client";
import { useApiData } from "../hooks/useApiData";
import { classLabel, days } from "../data/achievements";

const TABS = [
  { key: "guildas", label: "Guildas" },
  { key: "ranking", label: "Ranking" },
  { key: "amigos", label: "Amigos" },
  { key: "mural", label: "Mural de missões" },
];

const profilePath = (username) => `/jogador/${encodeURIComponent(username)}`;

function PlayerRow({ player, note, children }) {
  return (
    <li className={`panel ${styles.friend}`}>
      <Link to={profilePath(player.username)} className={styles.friendLink}>
        <span className={`slot ${styles.friendPortrait}`}><Avatar equipped={player.equipped} size={44} /></span>
        <span className={styles.friendText}>
          <span className={styles.friendName}>{player.username}</span>
          <span className={styles.friendNote}>{note ?? `${classLabel(player.classPlayer)} de nível ${player.level}`}</span>
        </span>
      </Link>
      {children && <span className={styles.friendActions}>{children}</span>}
    </li>
  );
}

function Friends() {
  const { status, data, error, reload, setData } = useApiData(() => Social.friends(), []);
  const [name, setName] = useState("");
  const [results, setResults] = useState(null);
  const [message, setMessage] = useState("");

  async function act(action) {
    try {
      setData(await action());
    } catch (err) {
      reportError(err);
      reload();
    }
  }

  async function search(event) {
    event.preventDefault();
    setMessage("");
    if (name.trim().length < 2) {
      setMessage("Digite pelo menos 2 letras do nome.");
      return;
    }
    try {
      const found = await Social.searchPlayers(name);
      setResults(found.filter((player) => !player.me));
    } catch (err) {
      setMessage(err.message);
    }
  }

  async function add(username) {
    try {
      setData(await Social.requestFriend(username));
      setMessage(`Pedido enviado para ${username}.`);
      setResults(null);
      setName("");
    } catch (err) {
      setMessage(err.message);
    }
  }

  if (status === "loading") return <p className="lead" role="status">Carregando seus amigos...</p>;
  if (status === "error") return <p role="alert" className="field-error">{error}</p>;

  const { friends, received, sent } = data;
  const pendingIds = new Set([...friends, ...received.map((r) => r.player), ...sent.map((r) => r.player)].map((p) => p.idAccount));

  return (
    <div className={styles.social}>
      <form className={styles.actions} onSubmit={search}>
        <div className={styles.search}>
          <SearchIcon size={18} className={styles.searchIcon} />
          <label htmlFor="busca-jogador" className="sr-only">Buscar jogador pelo nome</label>
          <input id="busca-jogador" type="search" className={`px-input ${styles.searchInput}`} placeholder="Buscar jogador pelo nome..." value={name} onChange={(e) => setName(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary">Buscar</button>
      </form>
      {message && <p role="status" className={styles.message}>{message}</p>}
      {results && (
        results.length === 0 ? <p className="empty">Ninguém com esse nome. Confira a grafia e tente de novo.</p> : (
          <ul className={styles.friends} aria-label="Resultado da busca">
            {results.map((player) => (
              <PlayerRow key={player.idAccount} player={player}>
                {pendingIds.has(player.idAccount)
                  ? <span className="meta">{player.friend ? "Amizade feita" : "Pedido pendente"}</span>
                  : <button type="button" className="btn btn-sm btn-outline" onClick={() => add(player.username)}>Adicionar</button>}
              </PlayerRow>
            ))}
          </ul>
        )
      )}

      {received.length > 0 && (
        <section className={styles.block}>
          <h2 className="h2">Pedidos de amizade</h2>
          <ul className={styles.friends}>
            {received.map((request) => (
              <PlayerRow key={request.idFriendship} player={request.player} note="Quer ser sua amizade na Taverna">
                <button type="button" className="btn btn-sm btn-primary" onClick={() => act(() => Social.acceptFriend(request.idFriendship))}>Aceitar</button>
                <button type="button" className="btn btn-sm" onClick={() => act(() => Social.removeFriend(request.idFriendship))}>Recusar</button>
              </PlayerRow>
            ))}
          </ul>
        </section>
      )}

      <section className={styles.block}>
        <h2 className="h2">Amigos</h2>
        {friends.length === 0 ? (
          <p className="empty">Você ainda não tem amigos na Taverna. Busque alguém pelo nome acima ou abra um perfil no ranking.</p>
        ) : (
          <ul className={styles.friends}>
            {friends.map((friend) => (
              <PlayerRow key={friend.idAccount} player={friend}
                note={`${classLabel(friend.classPlayer)} de nível ${friend.level}${friend.streak > 0 ? `, ${days(friend.streak)} seguidos` : ""}`} />
            ))}
          </ul>
        )}
      </section>

      {sent.length > 0 && (
        <section className={styles.block}>
          <h2 className="h2">Pedidos enviados</h2>
          <ul className={styles.friends}>
            {sent.map((request) => (
              <PlayerRow key={request.idFriendship} player={request.player} note="Esperando resposta">
                <button type="button" className="btn btn-sm" onClick={() => act(() => Social.removeFriend(request.idFriendship))}>Cancelar</button>
              </PlayerRow>
            ))}
          </ul>
        </section>
      )}
    </div>
  );
}

function GuildAction({ guild, onChange }) {
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);

  async function run(action, goToGuild = false) {
    setBusy(true);
    try {
      const result = await action();
      if (goToGuild && result?.guild?.myStatus === "MEMBER") navigate(`/guilda/${guild.idGuild}`);
      else await onChange();
    } catch (err) {
      reportError(err);
    } finally {
      setBusy(false);
    }
  }

  if (guild.myStatus === "LEADER" || guild.myStatus === "MEMBER") {
    return <Link to={`/guilda/${guild.idGuild}`} className="btn btn-sm btn-primary">{guild.myStatus === "LEADER" ? "Sua guilda" : "Abrir"}</Link>;
  }
  if (guild.myStatus === "REQUESTED") {
    return <button type="button" className="btn btn-sm" disabled={busy} onClick={() => run(() => Social.cancelGuildRequest(guild.idGuild))}>Cancelar pedido</button>;
  }
  if (guild.myStatus === "INVITED") {
    return <button type="button" className="btn btn-sm btn-primary" disabled={busy} onClick={() => run(() => Social.joinGuild(guild.idGuild), true)}>Aceitar convite</button>;
  }
  if (guild.members >= guild.capacity) {
    return <button type="button" className="btn btn-sm" disabled>Cheia</button>;
  }
  return (
    <button type="button" className="btn btn-sm btn-outline" disabled={busy} onClick={() => run(() => Social.joinGuild(guild.idGuild), true)}>
      {guild.open ? "Entrar" : "Pedir para entrar"}
    </button>
  );
}

function InvitesDialog({ invites, onClose, onChange }) {
  const navigate = useNavigate();
  async function run(action, guildId) {
    try {
      await action();
      if (guildId) navigate(`/guilda/${guildId}`);
      else onChange();
    } catch (err) {
      reportError(err);
    }
  }
  return (
    <Modal id="convites" title="Convites" onClose={onClose}>
      {invites.length === 0 ? (
        <p className="empty">Nenhum convite por enquanto. Quando alguém que lidera uma guilda convidar você, o convite aparece aqui.</p>
      ) : (
        <ul className={styles.invites}>
          {invites.map((invite) => (
            <li key={invite.idGuildRequest} className={styles.invite}>
              <span><strong>{invite.guildName}</strong>, liderada por {invite.guildLeader}</span>
              <span className={styles.friendActions}>
                <button type="button" className="btn btn-sm btn-primary" onClick={() => run(() => Social.acceptInvite(invite.idGuildRequest), invite.guildId)}>Entrar</button>
                <button type="button" className="btn btn-sm" onClick={() => run(() => Social.declineInvite(invite.idGuildRequest))}>Recusar</button>
              </span>
            </li>
          ))}
        </ul>
      )}
    </Modal>
  );
}

function Guilds() {
  const navigate = useNavigate();
  const [search, setSearch] = useState("");
  const guilds = useApiData(() => Social.guilds(), []);
  const invites = useApiData(() => Social.myInvites(), []);
  const [creating, setCreating] = useState(false);
  const [showInvites, setShowInvites] = useState(false);

  const reloadAll = () => {
    guilds.reload();
    invites.reload();
  };
  const text = search.trim().toLowerCase();
  const list = (guilds.data ?? []).filter((guild) => guild.name.toLowerCase().includes(text));
  const inviteCount = invites.data?.length ?? 0;

  return (
    <>
      <div className={styles.actions}>
        <div className={styles.search}>
          <SearchIcon size={18} className={styles.searchIcon} />
          <label htmlFor="busca-guilda" className="sr-only">Buscar guilda</label>
          <input id="busca-guilda" type="search" className={`px-input ${styles.searchInput}`} placeholder="Buscar guilda..." value={search} onChange={(event) => setSearch(event.target.value)} />
        </div>
        <button type="button" className="btn" onClick={() => setShowInvites(true)}>
          Convites {inviteCount > 0 && <span className={styles.count}>{inviteCount}</span>}
        </button>
        <button type="button" className="btn btn-primary" onClick={() => setCreating(true)}>+ Criar guilda</button>
      </div>

      {guilds.status === "loading" && <p className="lead" role="status">Carregando as guildas...</p>}
      {guilds.status === "error" && <p role="alert" className="field-error">{guilds.error}</p>}
      {guilds.data && (list.length === 0 ? (
        <p className="empty">{guilds.data.length === 0 ? "Ainda não há guildas na Taverna. Que tal criar a primeira?" : "Nenhuma guilda com esse nome. Tente outra busca ou crie a sua."}</p>
      ) : (
        <div className={styles.grid}>
          {list.map((guild) => (
            <article key={guild.idGuild} className={styles.guild}>
              <div className={styles.cloth} style={{ "--cloth": `var(--tone-${guild.tone}-bg)`, "--cloth-line": `var(--tone-${guild.tone}-line)`, "--cloth-ink": `var(--tone-${guild.tone})` }}>
                <ShieldIcon size={56} className={styles.emblem} />
                <h2 className={styles.guildName}>
                  {guild.myStatus === "LEADER" || guild.myStatus === "MEMBER" ? <Link to={`/guilda/${guild.idGuild}`}>{guild.name}</Link> : guild.name}
                </h2>
                <p className={styles.guildMeta}>Liderada por <Link to={profilePath(guild.leader)}>{guild.leader}</Link></p>
                {guild.description && <p className={styles.guildDesc}>{guild.description}</p>}
                <p className={styles.seatsText}>{guild.open ? "Aberta" : "Com aprovação"}</p>
                <div className={styles.seatsBar} role="img" aria-label={`${guild.members} de ${guild.capacity} vagas ocupadas`}>
                  <span style={{ width: `${Math.min(100, (guild.members / guild.capacity) * 100)}%` }} />
                </div>
                <p className={styles.seatsText}>{guild.members} de {guild.capacity} vagas</p>
              </div>
              <GuildAction guild={guild} onChange={reloadAll} />
            </article>
          ))}
        </div>
      ))}

      {creating && (
        <GuildFormDialog onClose={() => setCreating(false)} onSaved={(detail) => navigate(`/guilda/${detail.guild.idGuild}`)} />
      )}
      {showInvites && (
        <InvitesDialog invites={invites.data ?? []} onClose={() => setShowInvites(false)} onChange={reloadAll} />
      )}
    </>
  );
}

function Mural() {
  const { status, data: posts, error, reload } = useApiData(() => Social.mural(), []);
  if (status === "loading") return <p className="lead" role="status">Carregando o mural...</p>;
  if (status === "error") return <p role="alert" className="field-error">{error}</p>;
  if (posts.length === 0) {
    return (
      <EmptyState art="quadro">
        Nada no mural ainda. Entre em uma guilda e publique uma missão para os outros adotarem. Quem lidera a guilda também pode criar missões em grupo.
      </EmptyState>
    );
  }
  return (
    <div className={styles.posts}>
      {posts.map((post) => <GuildPostCard key={post.idGuildPost} post={post} onChange={reload} showGuild />)}
    </div>
  );
}

export default function Tavern() {
  const [params, setParams] = useSearchParams();
  const activeTab = TABS.find((tab) => tab.key === params.get("aba")) ?? TABS[0];
  const setActiveTab = (tab) => setParams(tab.key === "guildas" ? {} : { aba: tab.key }, { replace: true });

  return (
    <div className={`page ${styles.page}`}>
      <section>
        <h1 className="title">Taverna</h1>
        <p className="lead">Entre em uma guilda para cumprir missões em grupo ou crie a sua.</p>
      </section>

      <div role="tablist" aria-label="Seções da taverna" className={`tabs ${styles.tabs}`}>
        {TABS.map((tab) => (
          <button key={tab.key} type="button" role="tab" aria-selected={activeTab.key === tab.key} className="tab" onClick={() => setActiveTab(tab)}>
            {tab.label}
          </button>
        ))}
      </div>

      {activeTab.key === "guildas" && <Guilds />}
      {activeTab.key === "ranking" && <Ranking />}
      {activeTab.key === "amigos" && <Friends />}
      {activeTab.key === "mural" && <Mural />}
    </div>
  );
}
