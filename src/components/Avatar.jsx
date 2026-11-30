import { spriteRects } from "../data/spriteArt";
import { SPRITES } from "../data/sprites";
import { ItemManager } from "../manager/ItemManager";

// Ordem das camadas, de trás para a frente. A casa não aparece no personagem.
const LAYER_ORDER = ["cenario", "base", "calca", "bota", "armadura", "capacete", "arma", "pet"];

function Layer({ sprite, src }) {
  if (src) return <image href={src} x="0" y="0" width="32" height="32" style={{ imageRendering: "pixelated" }} />;
  return (
    <g>
      {spriteRects(sprite).map((r, i) => (
        <rect key={i} x={r.x} y={r.y} width={r.w} height="1" fill={r.fill} />
      ))}
    </g>
  );
}

/**
 * Avatar montado em camadas: personagem base + o que estiver equipado.
 * equipped: { [slot]: itemId } — o mesmo formato do ItemManager.getEquipped().
 */
export function Avatar({ equipped = {}, size = 96, label, className = "" }) {
  const layers = LAYER_ORDER.map((slot) => {
    if (slot === "base") return { slot, sprite: "base" };
    const slug = equipped[slot];
    if (!slug) return null;
    const item = ItemManager.getItem(slug);
    // Sem o catálogo carregado (ex.: na landing, antes do login), o sprite tem o nome do item sem o número
    const sprite = item?.sprite ?? (SPRITES[slug.replace(/_\d+$/, "")] ? slug.replace(/_\d+$/, "") : null);
    if (!sprite && !item?.layerSrc) return null;
    return { slot, sprite, src: item?.layerSrc };
  }).filter(Boolean);

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 32 32"
      shapeRendering="crispEdges"
      className={className}
      role={label ? "img" : undefined}
      aria-label={label}
      aria-hidden={label ? undefined : true}
    >
      {layers.map((layer) => (
        <Layer key={layer.slot} sprite={layer.sprite} src={layer.src} />
      ))}
    </svg>
  );
}
