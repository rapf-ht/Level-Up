import { useEffect } from "react";
import { loadAll } from "../store/gameStore";
import { checkAchievements } from "../api/social";
import { ItemManager } from "../manager/ItemManager";
import { Avatar } from "../components/Avatar";
import { Outlet, Link, Navigate, NavLink, ScrollRestoration, useLocation } from "react-router-dom";
import { isLoggedIn } from "../api/account";
import styles from "./RootLayout.module.css";
import { MissionManager } from "../manager/MissionManager";
import { useGameData } from "../hooks/useGameData";
import { GameEffects } from "../components/GameEffects";
import { useTheme } from "../hooks/useTheme";
import { NotificationBell } from "../components/NotificationBell";
import { UndoToast } from "../components/UndoToast";
import { ErrorToast } from "../components/ErrorToast";
import { WelcomeModal } from "../components/WelcomeModal";
import { BagIcon, GridIcon, HomeIcon, MoonIcon, MugIcon, SunIcon, UserIcon } from "../components/PixelIcons";

const MAIN_NAV = [
  { to: "/home", label: "Início" },
  { to: "/areas-da-vida", label: "Missões" },
  { to: "/inventario", label: "Inventário" },
  { to: "/bazar-magico", label: "Bazar" },
  { to: "/tavern", label: "Taverna" },
];

const MOBILE_NAV = [
  { to: "/home", label: "Início", Icon: HomeIcon },
  { to: "/areas-da-vida", label: "Missões", Icon: GridIcon },
  { to: "/bazar-magico", label: "Bazar", Icon: BagIcon },
  { to: "/inventario", label: "Inventário", Icon: UserIcon },
  { to: "/tavern", label: "Taverna", Icon: MugIcon },
];

export default function RootLayout() {
  const { player, status, error, account } = useGameData();
  const loggedIn = isLoggedIn();
  const { theme, toggleTheme } = useTheme();
  const location = useLocation();
  const isLight = theme === "light";

  // Ao abrir o app logado: carrega tudo da API e depois aplica o castigo das diárias perdidas
  useEffect(() => {
    if (!loggedIn || status !== "idle") return;
    loadAll().then(() => {
      MissionManager.checkFailedDailies().catch(() => {});
      checkAchievements();
    });
  }, [loggedIn, status]);

  if (!loggedIn) {
    return <Navigate to="/entrar" replace state={{ from: location.pathname + location.search }} />;
  }

  return (
    <div className={styles.shell}>
      <GameEffects />
      {status === "ready" && account?.onboardingPending && <WelcomeModal />}
      <UndoToast />
      <ErrorToast />
      <header className={styles.header}>
        <div className={styles.headerInner}>
          <Link to="/home" className={styles.logoLink}>
            <img src="/ui/logo.png" alt="Level Up" className={`${styles.logo} pixel-img`} />
          </Link>
          <nav aria-label="Principal" className={styles.nav}>
            {MAIN_NAV.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) => `${styles.navLink} ${isActive ? styles.navActive : ""}`}
              >
                {item.label}
              </NavLink>
            ))}
          </nav>
          <div className={styles.status}>
            <div className={styles.gold}>
              <img src="/ui/coin.svg" alt="" className={`${styles.coin} pixel-img`} />
              <span className="sr-only">Ouro:</span>
              <span>{player.gold}</span>
            </div>
            <button
              type="button"
              aria-label={isLight ? "Mudar para o tema escuro" : "Mudar para o tema claro"}
              title={isLight ? "Tema escuro (masmorra)" : "Tema claro (pergaminho)"}
              className={styles.iconButton}
              onClick={toggleTheme}
            >
              {isLight ? <MoonIcon size={18} /> : <SunIcon size={20} />}
            </button>
            <NotificationBell />
            <Link to="/inventario" aria-label="Seu perfil" className={styles.avatar}>
              <Avatar equipped={ItemManager.getEquipped()} size={40} />
            </Link>
          </div>
        </div>
      </header>

      <main className={styles.main}>
        <ScrollRestoration />
        {status === "ready" ? (
          <Outlet />
        ) : status === "error" ? (
          <div className={`page ${styles.state}`} role="alert">
            <h1 className="title">Não foi possível carregar seu jogo</h1>
            <p className="lead">{error}</p>
            <button type="button" className="btn btn-primary" onClick={() => loadAll()}>Tentar de novo</button>
          </div>
        ) : (
          <div className={`page ${styles.state}`} role="status">
            <img src="/ui/pergaminho.png" alt="" className={`${styles.stateIcon} pixel-img`} />
            <p className="lead">Carregando sua jornada...</p>
          </div>
        )}
      </main>

      <footer className={styles.footer}>
        <div className={styles.footerInner}>
          <img src="/ui/logo.png" alt="Level Up" className={`${styles.footerLogo} pixel-img`} />
          <Link to="/ajuda" className={styles.footerLink}>Ajuda</Link>
          <span>Projeto Integrador II</span>
        </div>
      </footer>

      <nav aria-label="Principal no celular" className={styles.mobileNav}>
        {MOBILE_NAV.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) => `${styles.mobileLink} ${isActive ? styles.mobileActive : ""}`}
          >
            <item.Icon size={22} />
            {item.label}
          </NavLink>
        ))}
      </nav>
    </div>
  );
}
