import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import styles from "./Auth.module.css";
import { resetPassword } from "../api/account";

// Tela aberta pelo link de redefinição (/redefinir-senha?token=...)
export default function RedefinirSenha() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const token = params.get("token") ?? "";
  const [values, setValues] = useState({ password: "", confirm: "" });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [loading, setLoading] = useState(false);

  const update = (field) => (event) => setValues({ ...values, [field]: event.target.value });

  async function handleSubmit(event) {
    event.preventDefault();
    const found = {};
    if (values.password.length < 8 || !/[a-z]/.test(values.password) || !/[A-Z]/.test(values.password)) {
      found.password = "A senha precisa de pelo menos 8 caracteres, com letras maiúsculas e minúsculas.";
    }
    if (values.confirm !== values.password) found.confirm = "As senhas não são iguais.";
    setErrors(found);
    setFormError("");
    if (Object.keys(found).length > 0) return;

    setLoading(true);
    try {
      await resetPassword({ token, password: values.password });
      navigate("/entrar", { replace: true, state: { notice: "Senha alterada. Entre com a senha nova." } });
    } catch (error) {
      setFormError(error.message);
      setLoading(false);
    }
  }

  return (
    <div className={styles.single}>
      <Link to="/" className={styles.singleLogoLink}>
        <img src="/ui/logo.png" alt="Level Up" className={`${styles.singleLogo} pixel-img`} />
      </Link>

      <div className={`panel ${styles.signupForm} ${styles.narrow}`}>
        {!token ? (
          <div className={styles.stack}>
            <h1 className={styles.signupTitle}>Link incompleto</h1>
            <p className="lead">Este endereço não tem o código de redefinição. Peça um link novo.</p>
            <Link to="/esqueci-senha" className={`btn btn-primary ${styles.submit}`}>Pedir novo link</Link>
          </div>
        ) : (
          <form onSubmit={handleSubmit} noValidate className={styles.stack}>
            <div>
              <h1 className={styles.signupTitle}>Crie uma senha nova</h1>
              <p className="lead">Use pelo menos 8 caracteres, com letras maiúsculas e minúsculas.</p>
            </div>
            {formError && (
              <p role="alert" className={styles.formError}>
                {formError} <Link to="/esqueci-senha">Pedir novo link</Link>
              </p>
            )}
            <div className="field">
              <label htmlFor="rs-senha" className="field-label">Senha nova</label>
              <input
                id="rs-senha"
                className={`px-input ${styles.input}`}
                type="password"
                autoComplete="new-password"
                value={values.password}
                onChange={update("password")}
                aria-invalid={Boolean(errors.password)}
                aria-describedby={errors.password ? "rs-senha-erro" : undefined}
              />
              {errors.password && <p id="rs-senha-erro" className="field-error">{errors.password}</p>}
            </div>
            <div className="field">
              <label htmlFor="rs-senha2" className="field-label">Confirmar senha nova</label>
              <input
                id="rs-senha2"
                className={`px-input ${styles.input}`}
                type="password"
                autoComplete="new-password"
                value={values.confirm}
                onChange={update("confirm")}
                aria-invalid={Boolean(errors.confirm)}
                aria-describedby={errors.confirm ? "rs-senha2-erro" : undefined}
              />
              {errors.confirm && <p id="rs-senha2-erro" className="field-error">{errors.confirm}</p>}
            </div>
            <button type="submit" className={`btn btn-primary ${styles.submit}`} disabled={loading}>
              {loading ? "Salvando..." : "Salvar senha nova"}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
