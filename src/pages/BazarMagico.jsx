import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import styles from "./BazarMagico.module.css";
import { ItemManager } from "../manager/ItemManager";
import { ITEM_CATEGORIES as CATEGORIES, categoryOf, tagFor } from "../data/itemCategories";
import { useGameData } from "../hooks/useGameData";
import { CheckIcon } from "../components/PixelIcons";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { EmptyState } from "../components/EmptyState";

function ItemCard({ item, owned, price, priceShort, action }) {
  return (
    <article className={`panel ${styles.card}`}>
      <div className={`shelf ${styles.picture}`}>
        <img src={item.icon} alt={item.name} className={priceShort ? styles.dimmed : undefined} />
        <span className={styles.tag}>{tagFor(item)}</span>
        {item.premiumOnly && <span className={styles.patron}>Patrono</span>}
        {owned > 0 && <span className={styles.owned}>Você tem {owned}</span>}
      </div>
      <div className={styles.body}>
        <h2 className={styles.name}>{item.name}</h2>
        <p className={styles.description}>{item.description}</p>
        <div className={styles.footer}>
          <span className={`${styles.price} ${priceShort ? styles.priceShort : ""}`}>
            <img src="/ui/coin.svg" alt="" width="18" height="18" className="pixel-img" />
            <span className="sr-only">Preço:</span>
            {price}
          </span>
          {action}
        </div>
      </div>
    </article>
  );
}

export default function BazarMagico() {
  const { player, account } = useGameData();
  const isPatron = Boolean(account?.isPremium);
  const [mode, setMode] = useState("comprar");
  const [filter, setFilter] = useState(null);
  const [toast, setToast] = useState(null);
  const [pending, setPending] = useState(null);

  useEffect(() => {
    if (!toast) return undefined;
    // Avisos com botão ficam mais tempo na tela, para dar tempo de usar o botão
    const timer = setTimeout(() => setToast(null), toast.equipId ? 7000 : 3000);
    return () => clearTimeout(timer);
  }, [toast]);

  const matches = (item) => !filter || categoryOf(item) === filter;
  const inventory = ItemManager.getInventoryWithDetails();
  const catalog = ItemManager.getCatalog();
  const source = mode === "comprar" ? catalog : inventory;
  const countIn = (value) => source.filter((item) => !value || categoryOf(item) === value).length;
  const shopItems = catalog.filter(matches);
  const sellItems = inventory.filter(matches);

  return (
    <div className="page">
      <section className="page-head">
        <div>
          <h1 className="title">Bazar Mágico</h1>
          <p className="lead">Troque o ouro das suas missões por poções, armas, roupas e mascotes.</p>
        </div>
        <div role="tablist" aria-label="Modo" className={styles.modes}>
          {[["comprar", "Comprar"], ["vender", "Vender"]].map(([value, label]) => (
            <button
              key={value}
              type="button"
              role="tab"
              aria-selected={mode === value}
              className={`${styles.mode} ${mode === value ? styles.modeActive : ""}`}
              onClick={() => setMode(value)}
            >
              {label}
            </button>
          ))}
        </div>
      </section>

      <nav aria-label="Categorias" className={styles.filters}>
        {CATEGORIES.map((item) => (
          <button
            key={item.label}
            type="button"
            aria-pressed={filter === item.value}
            className={`${styles.filter} ${filter === item.value ? styles.filterActive : ""}`}
            onClick={(event) => {
              setFilter(item.value);
              // No celular a faixa de categorias rola para o lado: traz a escolhida para a vista
              event.currentTarget.scrollIntoView({ block: "nearest", inline: "nearest" });
            }}
          >
            {item.label} <span className={styles.filterCount}>{countIn(item.value)}</span>
          </button>
        ))}
      </nav>

      {mode === "comprar" && (
        shopItems.length === 0 ? (
          <EmptyState art="bau">Não há itens desse tipo à venda no momento. Confira as outras categorias.</EmptyState>
        ) : (
          <div className={styles.grid}>
            {shopItems.map((item) => {
              const missing = item.price - player.gold;
              return (
                <ItemCard
                  key={item.id}
                  item={item}
                  owned={ItemManager.getItemQuantity(item.id)}
                  price={item.price}
                  priceShort={missing > 0}
                  action={
                    item.premiumOnly && !isPatron ? (
                      <Link to="/premium" className="btn btn-sm">Só para Patronos</Link>
                    ) : missing > 0 ? (
                      <button type="button" className="btn btn-sm" disabled>Faltam {missing} G</button>
                    ) : (
                      <button
                        type="button"
                        className={`btn btn-sm btn-primary ${styles.buy}`}
                        onClick={() => setPending(item)}
                      >
                        Comprar
                      </button>
                    )
                  }
                />
              );
            })}
          </div>
        )
      )}

      {mode === "vender" && (
        sellItems.length === 0 ? (
          <EmptyState art="mochila">Você ainda não tem nada desse tipo para vender. Os itens comprados aparecem aqui.</EmptyState>
        ) : (
          <div className={styles.grid}>
            {sellItems.map((item) => (
              <ItemCard
                key={item.id}
                item={item}
                owned={item.quantity}
                price={item.sellPrice}
                action={
                  <button
                    type="button"
                    className="btn btn-sm btn-outline"
                    onClick={async () => setToast(await ItemManager.sellItem(item.id))}
                  >
                    Vender
                  </button>
                }
              />
            ))}
          </div>
        )
      )}

      <ConfirmDialog
        open={Boolean(pending)}
        title={pending ? `Comprar ${pending.name}?` : ""}
        confirmLabel={pending ? `Comprar por ${pending.price} G` : "Comprar"}
        onCancel={() => setPending(null)}
        onConfirm={async () => {
          const item = pending;
          setPending(null);
          const result = await ItemManager.buyItem(item.id);
          setToast(result.success && item.slot ? { ...result, equipId: item.id } : result);
        }}
      >
        {pending && (
          <>
            <div className={styles.confirmItem}>
              <img src={pending.icon} alt="" />
              <p>{pending.description}</p>
            </div>
            <dl className={styles.ledger}>
              <div><dt>Seu ouro agora</dt><dd>{player.gold} G</dd></div>
              <div><dt>Preço</dt><dd>-{pending.price} G</dd></div>
              <div className={styles.ledgerTotal}><dt>Depois da compra</dt><dd>{player.gold - pending.price} G</dd></div>
            </dl>
          </>
        )}
      </ConfirmDialog>

      {toast && (
        <div role="status" className={`toast ${toast.success ? "" : "toast-error"}`}>
          {toast.success && <CheckIcon size={16} />}
          <span className={styles.toastText}>{toast.message}</span>
          {toast.equipId && (
            <button
              type="button"
              className={styles.toastAction}
              onClick={async () => setToast(await ItemManager.equipItem(toast.equipId))}
            >
              Equipar agora
            </button>
          )}
        </div>
      )}
    </div>
  );
}
