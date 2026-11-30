import { useEffect, useState } from "react";

// Aviso de erro global: mostra por alguns segundos a mensagem de uma ação que falhou na API.
export function ErrorToast() {
  const [message, setMessage] = useState("");

  useEffect(() => {
    const onError = (event) => setMessage(event.detail);
    window.addEventListener("appError", onError);
    return () => window.removeEventListener("appError", onError);
  }, []);

  useEffect(() => {
    if (!message) return undefined;
    const timer = setTimeout(() => setMessage(""), 5000);
    return () => clearTimeout(timer);
  }, [message]);

  if (!message) return null;
  return (
    <div role="alert" className="toast toast-error">
      {message}
    </div>
  );
}
