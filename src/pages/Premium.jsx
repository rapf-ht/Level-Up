import { useState } from "react";
import { Link } from "react-router-dom";
import styles from "./Premium.module.css";
import { CheckIcon } from "../components/PixelIcons";
import { useGameData } from "../hooks/useGameData";
import { setPremium } from "../api/account";
import { reportError } from "../api/client";

const PERKS = [
  { title: "Bazar do Patrono", text: "Itens exclusivos, como a Coroa do Patrono e o cenário do castelo." },
  { title: "Áreas da vida sem limite", text: "No plano básico, são até 3 áreas personalizadas. Patronos criam quantas quiserem." },
  { title: "Mais escudos de HP", text: "Você guarda até 3 escudos e recebe 2 novos por semana (no plano básico, até 2 escudos e 1 novo por semana). Cada escudo segura uma diária esquecida." },
  { title: "Guildas maiores", text: "Guildas lideradas por você aceitam até 100 membros (no plano básico, 30), e você pode participar de até 10 guildas (no básico, 4)." },
  { title: "Relatório do mês", text: "Um resumo de quanto você evoluiu em cada área, comparado com o mês anterior." },
];

const PLANS = [
  { key: "mensal", label: "Mensal", price: "R$ 9,90", period: "por mês" },
  { key: "anual", label: "Anual", price: "R$ 89,90", period: "por ano", note: "Sai por R$ 7,49 ao mês" },
];

export default function Premium() {
  const [plan, setPlan] = useState("anual");
  const [busy, setBusy] = useState(false);
  const isPatron = Boolean(useGameData().account?.isPremium);

  async function toggle(active) {
    setBusy(true);
    try {
      await setPremium(active);
    } catch (error) {
      reportError(error);
    }
    setBusy(false);
  }

  return (
    <div className={`page ${styles.page}`}>
      <section className={styles.intro}>
        <img src="/ui/escudo.png" alt="" className={`${styles.crest} pixel-img`} />
        <div>
          <h1 className="title">Torne-se Patrono</h1>
          <p className="lead">O jogo continua grátis. O Patrono ajuda a manter o Level Up no ar e libera alguns extras.</p>
        </div>
      </section>

      <div className={styles.layout}>
        <section className={`notice ${styles.perks}`} aria-labelledby="premium-perks">
          <h2 id="premium-perks" className={styles.perksTitle}>O que o Patrono recebe</h2>
          <ul className={styles.perkList}>
            {PERKS.map((perk) => (
              <li key={perk.title} className={styles.perk}>
                <CheckIcon size={14} className={styles.perkIcon} />
                <span>
                  <strong>{perk.title}.</strong> {perk.text}
                </span>
              </li>
            ))}
          </ul>
        </section>

        <section className={`frame ${styles.checkout}`} aria-labelledby="premium-plan">
          <h2 id="premium-plan" className="h2">Escolha o plano</h2>
          <div role="radiogroup" aria-labelledby="premium-plan" className={styles.plans}>
            {PLANS.map((item) => {
              const selected = plan === item.key;
              return (
                <label key={item.key} className={`${styles.plan} ${selected ? styles.planOn : ""}`}>
                  <input type="radio" name="plano" className="sr-only" checked={selected} onChange={() => setPlan(item.key)} />
                  <span className={styles.planName}>{item.label}</span>
                  <span className={styles.planPrice}>{item.price}</span>
                  <span className={styles.planPeriod}>{item.period}</span>
                  {item.note && <span className={styles.planNote}>{item.note}</span>}
                </label>
              );
            })}
          </div>
          {isPatron ? (
            <>
              <p className={styles.active} role="status">Você é Patrono. As vantagens já estão valendo.</p>
              <Link to="/relatorio" className="btn btn-outline">Ver o relatório do mês</Link>
              <button type="button" className="btn" onClick={() => toggle(false)} disabled={busy}>
                {busy ? "Cancelando..." : "Cancelar o Patrono"}
              </button>
            </>
          ) : (
            <button type="button" className="btn btn-primary" onClick={() => toggle(true)} disabled={busy} aria-describedby="premium-soon">
              {busy ? "Ativando..." : "Assinar o Patrono"}
            </button>
          )}
          <p id="premium-soon" className={styles.soon}>
            Versão de demonstração: nenhum valor é cobrado. Você pode ativar e cancelar quando quiser.
          </p>
        </section>
      </div>

      <p className={styles.back}><Link to="/inventario">Voltar ao perfil</Link></p>
    </div>
  );
}
