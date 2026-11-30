import { Link } from "react-router-dom";
import styles from "./Ajuda.module.css";
import { DIFFICULTIES, DIFFICULTY_ORDER } from "../data/missions";

// Perguntas frequentes (mapa de navegação: "Ajuda, acesso pelo rodapé"). Os números vêm das regras do jogo.
const FAQ = [
  {
    q: "Qual a diferença entre hábito, diária e afazer?",
    a: (
      <>
        <p><strong>Hábito</strong> é algo que você quer fazer com mais frequência, como beber água. Registre sempre que fizer; não há prazo nem penalidade.</p>
        <p><strong>Diária</strong> aparece todos os dias, como ler 10 páginas. Cumpri-la mantém sua sequência; esquecê-la custa HP.</p>
        <p><strong>Afazer</strong> é uma tarefa feita uma única vez, como pagar uma conta. O prazo é opcional.</p>
      </>
    ),
  },
  {
    q: "Quanto XP e ouro cada missão vale?",
    a: (
      <>
        <table className={styles.table}>
          <thead>
            <tr><th>Dificuldade</th><th>XP</th><th>Ouro</th><th>HP perdido (diária esquecida)</th></tr>
          </thead>
          <tbody>
            {DIFFICULTY_ORDER.map((key) => (
              <tr key={key}>
                <td>{DIFFICULTIES[key].label}</td>
                <td>{DIFFICULTIES[key].xp}</td>
                <td>{DIFFICULTIES[key].gold}</td>
                <td>{DIFFICULTIES[key].hpLoss}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <p>A classe muda um pouco a conta: o Mago ganha 20% a mais de XP em missões de Estudos, o Ladino ganha 20% a mais de ouro e o Guerreiro leva 20% menos dano.</p>
      </>
    ),
  },
  {
    q: "O que acontece se eu esquecer uma diária?",
    a: (
      <p>
        Cada diária que fica sem ser cumprida até a meia-noite custa HP, conforme a dificuldade. Se você passar dias sem abrir o
        app, contam no máximo os últimos 7 dias. Se o HP chegar a zero, você perde 1 nível e o XP daquele nível; o ouro fica e o HP
        volta cheio.
      </p>
    ),
  },
  {
    q: "Como funcionam os escudos de HP?",
    a: (
      <p>
        Cada escudo segura uma diária esquecida: ela não tira HP. Os escudos são usados sozinhos, começando pelas diárias que
        tirariam mais HP. No plano básico, você guarda até 2 escudos e recebe 1 novo no início de cada semana, se houver vaga.
        Patronos guardam até 3 e recebem 2 por semana. Toda conta começa com as vagas cheias.
      </p>
    ),
  },
  {
    q: "Como subo de nível?",
    a: <p>Cada nível pede o número do nível vezes 100 de XP (o nível 1 pede 100, o 2 pede 200 e assim por diante). Ao subir, o HP volta cheio e você ganha 50 de ouro.</p>,
  },
  {
    q: "Marquei uma missão por engano. Dá para desfazer?",
    a: <p>Sim. Logo depois de cumprir, aparece um aviso com o botão Desfazer por alguns segundos. Ele devolve a missão ao quadro e retira o XP e o ouro ganhos.</p>,
  },
  {
    q: "Para que serve o ouro?",
    a: <p>No Bazar Mágico você troca o ouro por poções, equipamentos, cenários, mascotes e casas. Os itens equipados aparecem no seu personagem, e a casa aparece no Início. Itens podem ser vendidos pela metade do preço.</p>,
  },
  {
    q: "Posso criar minhas próprias áreas da vida?",
    a: <p>Sim. Além das seis áreas que já vêm no jogo, o plano básico permite até 3 áreas personalizadas. Patronos não têm limite. Ao apagar uma área, as missões dela vão para Outros.</p>,
  },
  {
    q: "O que é o Modo foco?",
    a: <p>É um temporizador no estilo Pomodoro, disponível em todas as áreas: 25 minutos de foco numa missão só, seguidos de uma pausa. Ajuda quando está difícil começar.</p>,
  },
  {
    q: "Como funcionam as guildas?",
    a: (
      <p>
        Na Taverna você pode criar uma guilda ou entrar em uma. O líder decide se ela é aberta (qualquer um entra) ou fechada
        (é preciso pedir e ser aprovado), e também pode convidar pessoas. Cada guilda tem até 30 vagas (100 se o líder for
        Patrono), e cada jogador participa de até 4 guildas (10 se for Patrono).
      </p>
    ),
  },
  {
    q: "Como funciona o mural de missões?",
    a: (
      <p>
        Quem faz parte de uma guilda pode publicar uma missão no mural, e os outros membros podem adotá-la: ela vira uma
        missão comum na lista de cada pessoa. Quem lidera também pode criar missões em grupo, com uma meta de registros e um
        prazo. Cada membro registra a missão uma vez por dia e ganha o XP normal. Se a guilda bater a meta até o prazo, quem
        participou recebe um bônus com o XP e o ouro da dificuldade. Se não bater, ninguém perde nada.
      </p>
    ),
  },
  {
    q: "Como funcionam o ranking e as conquistas?",
    a: (
      <p>
        O ranking da Taverna mostra quem ganhou mais XP na semana, de domingo até hoje, e dá para ver só os amigos. As
        conquistas são desbloqueadas sozinhas conforme você avança, como cumprir a primeira missão ou passar 7 dias seguidos
        cumprindo missões. Elas aparecem no seu perfil público, e você recebe um aviso quando ganha uma nova.
      </p>
    ),
  },
  {
    q: "O que o Patrono oferece?",
    a: <p>Áreas da vida sem limite, guildas maiores e mais guildas por jogador, entre outras vantagens. Nesta versão de demonstração, a assinatura não cobra nada e pode ser cancelada quando você quiser.</p>,
  },
  {
    q: "Esqueci minha senha. E agora?",
    a: <p>Na tela de entrar, toque em Esqueci a senha e informe seu e-mail. Você recebe um link para criar uma senha nova, válido por 1 hora.</p>,
  },
  {
    q: "Onde meus dados ficam salvos?",
    a: <p>Sua conta, missões, áreas e itens ficam no servidor do Level Up, então aparecem em qualquer aparelho em que você entrar. O tema escolhido e as notificações ficam só no navegador.</p>,
  },
];

export default function Ajuda() {
  return (
    <div className={styles.wrap}>
      <header className={styles.top}>
        <Link to="/" aria-label="Level Up, página inicial">
          <img src="/ui/logo.png" alt="Level Up" className={`${styles.logo} pixel-img`} />
        </Link>
        <Link to="/home" className={styles.back}>Voltar ao jogo</Link>
      </header>
      <main className={`page ${styles.page}`}>
        <section>
          <h1 className="title">Ajuda</h1>
          <p className="lead">Respostas para as dúvidas mais comuns sobre o Level Up.</p>
        </section>
        <div className={styles.list}>
          {FAQ.map((item) => (
            <details key={item.q} className={`panel ${styles.item}`}>
              <summary className={styles.question}>{item.q}</summary>
              <div className={styles.answer}>{item.a}</div>
            </details>
          ))}
        </div>
      </main>
    </div>
  );
}
