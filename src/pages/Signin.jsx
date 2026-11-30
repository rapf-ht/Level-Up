import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import styles from "./Auth.module.css";
import { login } from "../api/account";

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export default function SigninForm() {
  const navigate = useNavigate();
  const location = useLocation();
  const [values, setValues] = useState({ email: "", password: "" });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [loading, setLoading] = useState(false);

  const update = (field) => (event) => setValues({ ...values, [field]: event.target.value });

  function validate() {
    const next = {};
    if (!EMAIL_PATTERN.test(values.email.trim())) next.email = "Digite um e-mail válido, como voce@email.com.";
    if (!values.password) next.password = "Digite sua senha.";
    return next;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    const found = validate();
    setErrors(found);
    setFormError("");
    if (Object.keys(found).length > 0) return;

    setLoading(true);
    try {
      await login({ email: values.email.trim(), password: values.password });
      // Volta para a tela que a pessoa tentou abrir antes de entrar, ou para o Início
      navigate(location.state?.from ?? "/home", { replace: true });
    } catch (error) {
      setErrors(error.fieldErrors ?? {});
      // Erro de um campo aparece só ao lado do campo, sem repetir no topo
      setFormError(Object.values(error.fieldErrors ?? {}).includes(error.message) ? "" : error.message);
      setLoading(false);
    }
  }

  return (
    <div className={styles.split}>
      <section className={styles.brand}>
        <img src="/ui/logo.png" alt="Level Up" className={`${styles.brandLogo} pixel-img`} />
        <p className={styles.brandText}>Cada tarefa se torna uma missão. Cumpra, ganhe XP e ouro e suba de nível.</p>
        <div className={styles.brandHero}>
          <img src="/ui/hero.png" alt="" className="pixel-img" />
          <div className={styles.brandPoints}>
            <span style={{ color: "var(--xp-text)" }}><i style={{ background: "var(--xp)" }} />XP a cada missão</span>
            <span style={{ color: "var(--gold)" }}><i style={{ background: "var(--gold)" }} />Ouro para o Bazar</span>
            <span style={{ color: "var(--hp-text)" }}><i style={{ background: "var(--hp)" }} />Não perca seu HP</span>
          </div>
        </div>
      </section>

      <section className={styles.formSide}>
        <form className={styles.signinForm} onSubmit={handleSubmit} noValidate>
          <div>
            <h1 className={styles.signinTitle}>Que bom ver você de novo!</h1>
            <p className="lead">Entre para continuar de onde parou.</p>
          </div>
          {location.state?.notice && !formError && <p role="status" className={styles.formNotice}>{location.state.notice}</p>}
          {formError && <p role="alert" className={styles.formError}>{formError}</p>}
          <div className="field">
            <label htmlFor="li-email" className="field-label">E-mail</label>
            <input
              id="li-email"
              className={`px-input ${styles.input}`}
              type="email"
              placeholder="voce@email.com"
              autoComplete="email"
              value={values.email}
              onChange={update("email")}
              aria-invalid={Boolean(errors.email)}
              aria-describedby={errors.email ? "li-email-erro" : undefined}
            />
            {errors.email && <p id="li-email-erro" className="field-error">{errors.email}</p>}
          </div>
          <div className="field">
            <div className={styles.passwordHead}>
              <label htmlFor="li-senha" className="field-label">Senha</label>
              <Link to="/esqueci-senha" className={styles.forgot}>Esqueci a senha</Link>
            </div>
            <input
              id="li-senha"
              className={`px-input ${styles.input}`}
              type="password"
              placeholder="••••••••"
              autoComplete="current-password"
              value={values.password}
              onChange={update("password")}
              aria-invalid={Boolean(errors.password)}
              aria-describedby={errors.password ? "li-senha-erro" : undefined}
            />
            {errors.password && <p id="li-senha-erro" className="field-error">{errors.password}</p>}
          </div>
          <button type="submit" className={`btn btn-primary ${styles.submit}`} disabled={loading}>
            {loading ? "Entrando..." : "Entrar"}
          </button>
          <p className={styles.switch}>Ainda não tem conta? <Link to="/signup">Criar personagem</Link></p>
        </form>
      </section>
    </div>
  );
}
