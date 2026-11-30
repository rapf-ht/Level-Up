import { useCallback, useEffect, useRef, useState } from "react";

// Carrega dados da API com estado de carregamento e erro, e expõe reload() e setData()
export function useApiData(loader, deps = []) {
  const [state, setState] = useState({ status: "loading", data: null, error: "" });
  const loaderRef = useRef(loader);
  loaderRef.current = loader;

  const reload = useCallback(() => {
    let active = true;
    loaderRef.current()
      .then((data) => active && setState({ status: "ready", data, error: "" }))
      .catch((error) => active && setState((prev) => ({ status: prev.data ? "ready" : "error", data: prev.data, error: error.message })));
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  useEffect(() => reload(), [reload]);

  const setData = useCallback((data) => setState({ status: "ready", data, error: "" }), []);
  return { ...state, reload, setData };
}
