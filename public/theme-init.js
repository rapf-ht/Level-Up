// Aplica o tema antes do primeiro desenho para não piscar: escolha salva, senão a do sistema.
(function () {
  var theme = "dark";
  try {
    var saved = localStorage.getItem("levelup-theme");
    if (saved === "light" || saved === "dark") theme = saved;
    else if (window.matchMedia("(prefers-color-scheme: light)").matches) theme = "light";
  } catch (e) {}
  document.documentElement.dataset.theme = theme;
  if (theme === "light") document.querySelector('meta[name="theme-color"]').content = "#e4d3aa";
})();
