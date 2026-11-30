import { useEffect } from "react";
import styles from "./MissionModal.module.css";
import { CloseIcon } from "./PixelIcons";

// Janela com o mesmo visual da janela de missão (fundo escuro, fecha com Esc ou clique fora)
export function Modal({ title, onClose, children, id = "modal" }) {
  useEffect(() => {
    const onKey = (event) => {
      if (event.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  return (
    <div className={styles.overlay} onClick={onClose}>
      <div role="dialog" aria-modal="true" aria-labelledby={`${id}-title`} className={styles.dialog} onClick={(event) => event.stopPropagation()}>
        <div className={styles.head}>
          <h2 id={`${id}-title`} className={styles.title}>{title}</h2>
          <button type="button" aria-label="Fechar" className={styles.close} onClick={onClose}>
            <CloseIcon size={14} />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}
