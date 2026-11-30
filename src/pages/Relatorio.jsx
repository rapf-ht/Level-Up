import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import styles from "./Relatorio.module.css";
import { api } from "../api/client";
import { useGameData } from "../hooks/useGameData";
import { EmptyState } from "../components/EmptyState";

const toKey = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;
const monthLabel = (key) => {
  const [year, month] = key.split("-").map(Number);
  const name = new Date(year, month - 1, 1).toLocaleDateString("pt-BR", { month: "long", year: "numeric" });
  return name.charAt(0).toUpperCase() + name.slice(1);
};

function shift(key, amount) {
  const [year, month] = key.split("-").map(Number);
  return toKey(new Date(year, month - 1 + amount, 1));
}

// Relatório do mês (vantagem do Patrono): missões, XP e ouro por área, comparado com o mês anterior
export default function Relatorio() {
  const { account } = useGameData();
  const isPatron = Boolean(account?.isPremium);
  const currentKey = toKey(new Date());
  const [month, setMonth] = useState(currentKey);
  const [state, setState] = useState({ status: "loading", report: null, error: "" });

  useEffect(() => {
    if (!isPatron) return undefined;
    let active = true;
    api(`/api/accomplish/report?month=${month}`)
      .then((report) => active && setState({ status: "ready", report, error: "" }))
      .catch((error) => active && setState({ status: "error", report: null, error: error.message }));
    return () => {
      active = false;
    };
  }, [month, isPatron]);

  function go(amount) {
    setState({ status: "loading", report: null, error: "" });
    setMonth(shift(month, amount));
  }

  if (!isPatron) {
    return (
      <div className="page">
        <h1 className="title">Relatório do mês</h1>
        <EmptyState art="trofeu">
          O relatório do mês é uma vantagem do Patrono. <Link to="/premium">Conheça o Patrono</Link>.
        </EmptyState>
      </div>
    );
  }

  const report = state.report;
  const maxXp = Math.max(1, ...(report?.areas ?? []).map((area) => area.xp));
  const diff = report ? report.xp - report.previousMonthXp : 0;

  return (
    <div className={`page ${styles.page}`}>
      <section className="page-head">
        <div>
          <h1 className="title">Relatório do mês</h1>
          <p className="lead">Quanto você evoluiu em cada área.</p>
        </div>
        <div className={styles.months}>
          <button type="button" className="btn btn-sm" onClick={() => go(-1)} aria-label="Mês anterior">‹</button>
          <span className={styles.monthName}>{monthLabel(month)}</span>
          <button type="button" className="btn btn-sm" onClick={() => go(1)} disabled={month >= currentKey} aria-label="Próximo mês">›</button>
        </div>
      </section>

      {state.status === "loading" && <p className="lead" role="status">Carregando o relatório...</p>}
      {state.status === "error" && <p role="alert" className="field-error">{state.error}</p>}

      {report && (
        <>
          <section className={`frame ${styles.summary}`}>
            <p>
              Em {monthLabel(month).toLowerCase()} você cumpriu <strong>{report.completed}</strong>{" "}
              {report.completed === 1 ? "missão" : "missões"}, ganhou <strong>{report.xp} XP</strong> e{" "}
              <strong>{report.gold} de ouro</strong>.
              {report.missed > 0 && ` ${report.missed} ${report.missed === 1 ? "diária ficou" : "diárias ficaram"} para trás.`}
              {diff > 0 && ` São ${diff} XP a mais que no mês anterior.`}
              {diff < 0 && ` São ${-diff} XP a menos que no mês anterior.`}
            </p>
          </section>

          {report.areas.length === 0 ? (
            <EmptyState art="quadro">Nenhuma missão cumprida neste mês ainda.</EmptyState>
          ) : (
            <section className={`panel ${styles.areas}`} aria-label="Resultado por área">
              <table className={styles.table}>
                <thead>
                  <tr><th>Área</th><th>XP</th><th className={styles.num}>Cumpridas</th><th className={styles.num}>Esquecidas</th><th className={styles.num}>Ouro</th></tr>
                </thead>
                <tbody>
                  {report.areas.map((area) => (
                    <tr key={area.slug}>
                      <td><span className="dot" style={{ "--area": `var(--area-${area.color.toLowerCase()})` }} /> {area.label}</td>
                      <td className={styles.barCell}>
                        <span className={styles.bar} style={{ width: `${(area.xp / maxXp) * 100}%` }} aria-hidden="true" />
                        <span className={styles.barValue}>{area.xp}</span>
                      </td>
                      <td className={styles.num}>{area.completed}</td>
                      <td className={styles.num}>{area.missed}</td>
                      <td className={styles.num}>{area.gold}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </section>
          )}
        </>
      )}
    </div>
  );
}
