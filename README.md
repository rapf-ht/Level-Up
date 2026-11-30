# Level Up

App de produtividade gamificado: tarefas viram missões de RPG. Front em React + Vite (raiz do repositório) e API em Java Spring Boot (pasta `backend`).

## Como rodar localmente

**Requisitos:** Node.js, JDK 21 ou mais novo e PostgreSQL 17.

1. **Banco de dados:** com o PostgreSQL rodando em `localhost:5432`, crie o banco:
   ```sql
   CREATE DATABASE levelup_db ENCODING 'UTF8';
   ```
   As tabelas, as áreas padrão e o catálogo de itens são criados automaticamente quando o backend sobe.
2. **Variáveis de ambiente:** `JAVA_HOME` apontando para o JDK e `DB_PASSWORD` com a senha do usuário `postgres`.
   Outras opcionais estão em `backend/src/main/resources/application.yml` (`JWT_SECRET`, `CORS_ALLOWED_ORIGINS`...) e na tabela do fim de [DEPLOY.md](DEPLOY.md).
3. **Backend** (porta 8080):
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
   Testes: `.\mvnw.cmd test` (o teste `ApiApplicationTests` precisa do banco rodando).
4. **Front** (porta 5173):
   ```powershell
   npm install
   npm run dev
   ```
   O front procura a API em `http://localhost:8080`. Para outro endereço, copie `.env.example` para `.env.local` e ajuste `VITE_API_URL`.

Todos os dados (conta, missões, áreas, inventário, guildas, ranking e conquistas) ficam no servidor, pela API com login JWT. No navegador ficam só o tema escolhido e as notificações.

## Como colocar online

O passo a passo para publicar o banco (Neon), a API (Render) e o site (Vercel) de graça está em [DEPLOY.md](DEPLOY.md).

---

# React + Vite

This template provides a minimal setup to get React working in Vite with HMR and some ESLint rules.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the ESLint configuration

If you are developing a production application, we recommend using TypeScript with type-aware lint rules enabled. Check out the [TS template](https://github.com/vitejs/vite/tree/main/packages/create-vite/template-react-ts) for information on how to integrate TypeScript and [`typescript-eslint`](https://typescript-eslint.io) in your project.
