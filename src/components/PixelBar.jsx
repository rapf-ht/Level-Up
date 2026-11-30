import { ShieldIcon } from "./PixelIcons";

export function PixelBar({ kind, value, max }) {
  const percent = max > 0 ? Math.max(0, Math.min((value / max) * 100, 100)) : 0;
  return (
    <div className={`bar bar-${kind}`}>
      <div style={{ width: `${percent}%` }} />
    </div>
  );
}

export function PlayerBars({ player }) {
  const xpNeeded = player.level * 100;
  return (
    <>
      <div className="bar-stack">
        <div className="bar-head">
          <span style={{ color: "var(--hp-text)" }}>HP</span>
          <span>{player.hp} / {player.maxHp}</span>
        </div>
        <PixelBar kind="hp" value={player.hp} max={player.maxHp} />
      </div>
      <div className="bar-stack">
        <div className="bar-head">
          <span style={{ color: "var(--xp-text)" }}>XP</span>
          <span>{player.xp} / {xpNeeded}</span>
        </div>
        <PixelBar kind="xp" value={player.xp} max={xpNeeded} />
      </div>
      {player.shieldSlots > 0 && (
        <div className="bar-stack shield-stack">
          <div className="bar-head">
            <span style={{ color: "var(--gold)" }}>Escudos de HP</span>
            <span>{player.shields} / {player.shieldSlots}</span>
          </div>
          <div
            className="shields"
            role="img"
            aria-label={`${player.shields} de ${player.shieldSlots} escudos. Cada escudo segura uma diária esquecida.`}
            title="Cada escudo segura uma diária esquecida. Um escudo novo chega toda semana."
          >
            {Array.from({ length: player.shieldSlots }, (_, i) => (
              <ShieldIcon key={i} size={20} className={i < player.shields ? "shield-on" : "shield-off"} />
            ))}
          </div>
        </div>
      )}
    </>
  );
}
