import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import styles from "./Auth.module.css";
import { register } from "../api/account";
import { CLASSES } from "../data/classes";
import { ClassIcon } from "../components/ClassIcon";

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const FIELD_IDS = { name: "cd-nome", email: "cd-email", password: "cd-senha", confirm: "cd-senha2" };

// Leva a pessoa até o primeiro campo com erro, para a mensagem não ficar fora da tela
function focusFirstError(errors) {
  const field = Object.keys(FIELD_IDS).find((key) => errors[key]);
  if (field) document.getElementById(FIELD_IDS[field])?.focus();
}

// Mesmas regras do backend (SignupDTO), para a pessoa ver o erro antes de enviar
function validate(values) {
  const errors = {};
  const name = values.name.trim();
  if (name.length < 3 || name.length > 50) errors.name = "Use de 3 a 50 caracteres no nome do personagem.";
  if (!EMAIL_PATTERN.test(values.email.trim())) errors.email = "Digite um e-mail válido, como voce@email.com.";
  if (values.password.length < 8 || !/[a-z]/.test(values.password) || !/[A-Z]/.test(values.password)) {
    errors.password = "A senha precisa de pelo menos 8 caracteres, com letras maiúsculas e minúsculas.";
  }
  if (values.confirm !== values.password) errors.confirm = "As senhas não são iguais.";
  return errors;
}

export default function SignupForm() {
  const navigate = useNavigate();
  const [values, setValues] = useState({ playerClass: CLASSES[0].name, name: "", email: "", password: "", confirm: "" });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [loading, setLoading] = useState(false);

  const update = (field) => (event) => setValues({ ...values, [field]: event.target.value });
  const describedBy = (id, field) => (errors[field] ? `${id}-erro` : undefined);

  async function handleSubmit(event) {
    event.preventDefault();
    const found = validate(values);
    setErrors(found);
    setFormError("");
    if (Object.keys(found).length > 0) return focusFirstError(found);

    setLoading(true);
    try {
      await register({ name: values.name.trim(), email: values.email.trim(), password: values.password, playerClass: values.playerClass });
      navigate("/home", { replace: true });
    } catch (error) {
      setErrors(error.fieldErrors ?? {});
      focusFirstError(error.fieldErrors ?? {});
      // Erro de um campo aparece só ao lado do campo, sem repetir no topo
      setFormError(Object.values(error.fieldErrors ?? {}).includes(error.message) ? "" : error.message);
      setLoading(false);
    }
  }

  return (
    <div className={styles.single}>
      <Link to="/" className={styles.singleLogoLink}>
        <img src="/ui/logo.png" alt="Level Up" className={`${styles.singleLogo} pixel-img`} />
      </Link>

      <form className={`panel ${styles.signupForm}`} onSubmit={handleSubmit} noValidate>
        <div>
          <h1 className={styles.signupTitle}>Toda lenda começa em algum lugar</h1>
          <p className="lead">Escolha sua classe e crie sua conta.</p>
        </div>
        {formError && <p role="alert" className={styles.formError}>{formError}</p>}

        <fieldset>
          <legend className={`field-label ${styles.legend}`}>Classe</legend>
          <div className={styles.classes}>
            {CLASSES.map((item) => {
              const selected = values.playerClass === item.name;
              return (
                <label key={item.name} className={`${styles.classCard} ${selected ? styles.classSelected : ""}`}>
                  <input
                    type="radio"
                    name="classe"
                    className="sr-only"
                    checked={selected}
                    onChange={() => setValues({ ...values, playerClass: item.name })}
                  />
                  <ClassIcon playerClass={item} />
                  <span className={styles.className}>{item.name}</span>
                  <span className={styles.classDescription}>{item.description}</span>
                </label>
              );
            })}
          </div>
        </fieldset>

        <div className="field">
          <label htmlFor="cd-nome" className="field-label">Nome do personagem</label>
          <input
            id="cd-nome"
            className={`px-input ${styles.input}`}
            type="text"
            placeholder="Nome que aparecerá na guilda"
            autoComplete="nickname"
            value={values.name}
            onChange={update("name")}
            aria-invalid={Boolean(errors.name)}
            aria-describedby={describedBy("cd-nome", "name")}
          />
          {errors.name && <p id="cd-nome-erro" className="field-error">{errors.name}</p>}
        </div>
        <div className="field">
          <label htmlFor="cd-email" className="field-label">E-mail</label>
          <input
            id="cd-email"
            className={`px-input ${styles.input}`}
            type="email"
            placeholder="voce@email.com"
            autoComplete="email"
            value={values.email}
            onChange={update("email")}
            aria-invalid={Boolean(errors.email)}
            aria-describedby={describedBy("cd-email", "email")}
          />
          {errors.email && <p id="cd-email-erro" className="field-error">{errors.email}</p>}
        </div>
        <div className={styles.passwords}>
          <div className={`field ${styles.password}`}>
            <label htmlFor="cd-senha" className="field-label">Senha</label>
            <input
              id="cd-senha"
              className={`px-input ${styles.input}`}
              type="password"
              placeholder="••••••••"
              autoComplete="new-password"
              value={values.password}
              onChange={update("password")}
              aria-invalid={Boolean(errors.password)}
              aria-describedby={errors.password ? "cd-senha-erro" : "cd-dica"}
            />
            {errors.password && <p id="cd-senha-erro" className="field-error">{errors.password}</p>}
          </div>
          <div className={`field ${styles.password}`}>
            <label htmlFor="cd-senha2" className="field-label">Confirmar senha</label>
            <input
              id="cd-senha2"
              className={`px-input ${styles.input}`}
              type="password"
              placeholder="••••••••"
              autoComplete="new-password"
              value={values.confirm}
              onChange={update("confirm")}
              aria-invalid={Boolean(errors.confirm)}
              aria-describedby={describedBy("cd-senha2", "confirm")}
            />
            {errors.confirm && <p id="cd-senha2-erro" className="field-error">{errors.confirm}</p>}
          </div>
          <p id="cd-dica" className={styles.hint}>Mínimo de 8 caracteres, com letras maiúsculas e minúsculas.</p>
        </div>

        <button type="submit" className={`btn btn-primary ${styles.submit}`} disabled={loading}>
          {loading ? "Criando personagem..." : "Começar aventura"}
        </button>
        <p className={styles.switch}>Já tem conta? <Link to="/entrar">Entrar</Link></p>
      </form>
    </div>
  );
}
