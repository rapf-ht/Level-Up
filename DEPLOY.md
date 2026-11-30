# Como colocar o Level Up online

Este guia coloca o app na internet de graça, para usar em qualquer computador sem instalar nada:

| Parte | Serviço | O que roda lá |
|---|---|---|
| Banco de dados | [Neon](https://neon.tech) | PostgreSQL |
| Back-end (API) | [Render](https://render.com) | Spring Boot, pela imagem em `backend/Dockerfile` |
| Front-end | [Vercel](https://vercel.com) | O site em React |

O código já está pronto: tudo o que muda entre o computador local e a versão online vem de variáveis de ambiente. Leva cerca de 30 minutos na primeira vez.

## 0. Antes de começar

1. Faça o commit e envie a branch para o GitHub (`git push`). Os três serviços publicam a partir do repositório, então só vai para o ar o que estiver lá.
2. Se quiser publicar pela `main`, junte a branch na `main` antes. Também dá para escolher a branch em cada serviço.
3. Crie uma conta em cada serviço. Entrar com a conta do GitHub é o caminho mais rápido.

## 1. Banco de dados no Neon

1. Crie um projeto novo. Escolha a região mais próxima do Brasil que aparecer (São Paulo, se houver; senão, uma dos Estados Unidos).
2. Na tela do projeto, abra **Connect** e copie a *connection string*. Ela tem este formato:
   ```
   postgresql://USUARIO:SENHA@ep-exemplo-123.sa-east-1.aws.neon.tech/neondb?sslmode=require
   ```
3. Separe os pedaços. O back-end (Java) precisa do endereço no formato JDBC, sem o usuário e a senha no meio:

   | Variável | Valor (seguindo o exemplo acima) |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://ep-exemplo-123.sa-east-1.aws.neon.tech/neondb?sslmode=require` |
   | `DB_USERNAME` | `USUARIO` |
   | `DB_PASSWORD` | `SENHA` |

   Guarde esses três valores para o próximo passo. As tabelas, as áreas padrão e o catálogo de itens são criados sozinhos quando a API sobe pela primeira vez.

## 2. API no Render

1. No painel, clique em **New**, depois em **Blueprint**, e escolha o repositório `Level-Up`. O Render lê o arquivo `render.yaml` e já sabe montar a API.
2. Ele vai pedir os valores das variáveis:

   | Variável | O que colocar |
   |---|---|
   | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Os valores do passo 1 |
   | `CORS_ALLOWED_ORIGINS` | Por enquanto, `http://localhost:5173`. Você troca no passo 4 |
   | `FRONTEND_URL` | Por enquanto, `http://localhost:5173`. Você troca no passo 4 |

   `JWT_SECRET` (o segredo do login) é gerado sozinho, e `SHOW_SQL` já vem desligado.
3. Confirme. O primeiro build leva de 5 a 10 minutos. Acompanhe em **Logs**: a API está no ar quando aparecer `Started ApiApplication`.
4. Copie o endereço do serviço, algo como `https://levelup-api.onrender.com`.
5. Teste no navegador: `https://levelup-api.onrender.com/api/items` deve responder com erro **401**. Isso é bom: quer dizer que a API está no ar e pedindo login.

## 3. Site na Vercel

1. Clique em **Add New**, depois em **Project**, e importe o repositório `Level-Up`. A Vercel reconhece que é um projeto Vite.
2. Em **Environment Variables**, adicione:

   | Variável | Valor |
   |---|---|
   | `VITE_API_URL` | O endereço do Render, **sem barra no final** (ex.: `https://levelup-api.onrender.com`) |

3. Clique em **Deploy**. Em um ou dois minutos sai o endereço do site, algo como `https://level-up.vercel.app`.

O arquivo `vercel.json` faz as páginas internas (como `/home` ou `/guilda/3`) abrirem direto pelo link ou ao recarregar.

## 4. Ligar o site à API

De volta ao Render, em **Environment**, troque:

| Variável | Valor |
|---|---|
| `CORS_ALLOWED_ORIGINS` | O endereço da Vercel, sem barra no final. Para continuar testando localmente também, separe por vírgula: `https://level-up.vercel.app,http://localhost:5173` |
| `FRONTEND_URL` | O endereço da Vercel |

Salve. O Render reinicia a API sozinho.

## 5. Testar

Abra o site, crie uma conta e faça o caminho completo: criar e cumprir uma missão, comprar um item no Bazar e criar uma guilda. Para a apresentação, vale criar uma conta de demonstração com alguns níveis, itens e uma guilda, como a do Lucas usada no vídeo.

## No dia da apresentação

- **Acorde o servidor antes.** No plano gratuito, o Render desliga a API depois de um tempo sem uso, e a primeira visita pode levar perto de um minuto. Abra o site e faça login uns 5 minutos antes de apresentar.
- **Tenha um plano B.** Deixe o vídeo do projeto à mão, caso a internet do lugar falhe.

## Plano B: apresentar pelo próprio PC

Se a versão online falhar, dá para deixar o PC de casa ligado servindo o app. Um túnel da Cloudflare cria um endereço público `https://….trycloudflare.com` que aponta para o seu computador. Não precisa de conta. O site e a API saem pelo mesmo endereço, porque o site encaminha as chamadas `/api` para o backend local.

**Uma vez só:** instale o cloudflared com `winget install --id Cloudflare.cloudflared` e feche e abra o terminal.

**No dia:**

1. Com o PostgreSQL rodando, na raiz do repositório, rode:
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\apresentar-pelo-pc.ps1
   ```
   O script sobe o backend (se ainda não estiver rodando), gera o site, abre o túnel e mostra o endereço numa linha com `trycloudflare.com`.
2. Abra esse endereço no celular para conferir e mande para você mesmo (WhatsApp, e-mail) para abrir na faculdade.
3. Deixe a janela aberta. O endereço muda toda vez que o túnel é reaberto.

**Para o PC não deixar o app fora do ar:**

- Em **Configurações › Sistema › Energia**, deixe a suspensão como **Nunca** enquanto estiver ligado na tomada.
- Pause as atualizações do Windows por uma semana, para ele não reiniciar sozinho.
- Rode o script já de saída de casa e teste o endereço pelo 4G do celular.

O túnel rápido da Cloudflare é feito para testes e não tem garantia de funcionamento. Por isso ele é o plano B, e o vídeo continua sendo o plano C.

## Se algo der errado

| Sintoma | Causa provável |
|---|---|
| O site abre, mas o login diz que não conseguiu conectar | A API está "dormindo" (espere um minuto e tente de novo) ou o `VITE_API_URL` está errado. Depois de corrigir o `VITE_API_URL`, faça um novo deploy na Vercel, porque ele entra no site na hora do build |
| Erro de CORS no console do navegador | O `CORS_ALLOWED_ORIGINS` não é igual ao endereço do site. Confira `https`, a barra no final e se é o endereço de produção (os endereços de *preview* da Vercel são outros) |
| O build do Render falha | Veja o erro em **Logs**. Os testes não rodam no build, então costuma ser código que não compila |
| A API não sobe e o log fala do banco | Confira `DB_URL` (precisa começar com `jdbc:postgresql://` e terminar com `?sslmode=require`), `DB_USERNAME` e `DB_PASSWORD` |
| "Esqueci a senha" não manda e-mail | O envio de e-mail ainda não existe: o link de redefinição aparece nos **Logs** do Render |

## Variáveis da API

Todas têm um valor padrão para rodar localmente, definido em `backend/src/main/resources/application.yml`.

| Variável | Para que serve | Padrão local |
|---|---|---|
| `DB_URL` | Endereço JDBC do banco | `jdbc:postgresql://localhost:5432/levelup_db` |
| `DB_USERNAME` / `DB_PASSWORD` | Usuário e senha do banco | `postgres` / vazio |
| `PORT` | Porta da API (o Render define sozinho) | `8080` |
| `JWT_SECRET` | Segredo que assina o login (mínimo de 32 caracteres) | Um valor só para desenvolvimento |
| `CORS_ALLOWED_ORIGINS` | Sites que podem chamar a API, separados por vírgula | `http://localhost:5173,http://localhost:3000` |
| `FRONTEND_URL` | Endereço do site, usado no link de redefinição de senha | `http://localhost:5173` |
| `SHOW_SQL` | Mostra as consultas SQL no log | `true` |
| `DB_POOL_SIZE` | Conexões abertas com o banco ao mesmo tempo | `5` |
