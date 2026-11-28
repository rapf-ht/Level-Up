# DER Relacional — Level-Up (v2)

Diagrama Relacional com tipos de dados, chaves primárias, estrangeiras, modelo histórico de execução das missões, consumíveis empilháveis e slots de equipamento (`v2_db_init.sql`).

```mermaid
erDiagram
    ACCOUNT {
        serial      id_account        PK  "Auto-incremento"
        varchar50   username              "NOT NULL UNIQUE"
        varchar255  email                 "NOT NULL UNIQUE"
        varchar255  password              "NOT NULL hash bcrypt"
        int         level                 "NOT NULL DEFAULT 1"
        int         xp_amount             "NOT NULL DEFAULT 0"
        int         hp_amount             "NOT NULL DEFAULT 100"
        int         max_hp                "NOT NULL DEFAULT 100"
        int         gc_amount             "NOT NULL DEFAULT 0"
        varchar20   class                 "NOT NULL CHECK (GUERREIRO, MAGO, LADINO)"
        date        last_daily_check      "NULL — último dia verificado"
        boolean     is_premium            "NOT NULL DEFAULT FALSE"
    }

    AREA {
        serial      id_area     PK  "Auto-incremento"
        varchar50   slug            "NOT NULL (único por escopo)"
        varchar50   label           "NOT NULL"
        varchar20   color           "NOT NULL CHECK (ROSA, ROXO, AZUL, CIANO, VERDE, LIMA, LARANJA, CINZA, OUTROS)"
        varchar255  hint            "NULL"
        boolean     is_custom       "NOT NULL DEFAULT TRUE"
        int         id_account  FK  "NULL — área global se nulo"
    }

    QUEST {
        serial      id_quest      PK  "Auto-incremento"
        varchar100  title             "NOT NULL"
        varchar500  description
        int         xp_reward         "NOT NULL DEFAULT 0"
        int         gc_amount         "NOT NULL DEFAULT 0"
        varchar20   difficulty        "NOT NULL CHECK (NOVATO, VETERANO, LENDARIO)"
        varchar20   mission_type      "NOT NULL DEFAULT AFAZER CHECK (HABITO, DIARIA, AFAZER)"
        date        due_date          "NULL — usado em AFAZER"
        int         id_area       FK  "NOT NULL"
        int         id_account    FK  "NULL — missão global se nulo"
        timestamp   created_at        "NOT NULL DEFAULT NOW()"
    }

    ITEM {
        serial      id_item      PK  "Auto-incremento"
        varchar60   slug             "NOT NULL UNIQUE"
        int         id_quest     FK  "NULL — recompensa opcional"
        varchar100  name             "NOT NULL"
        varchar255  description      "NULL"
        varchar255  icon             "NULL"
        varchar60   sprite           "NULL"
        int         gc_price         "NOT NULL CHECK (gc_price >= 0)"
        varchar20   type             "NOT NULL CHECK (CONSUMIVEL, EQUIPAMENTO, ROUPA, CENARIO, PET, CASA)"
        varchar20   slot             "NULL CHECK (CAPACETE, ARMADURA, CALCA, BOTA, ARMA, CENARIO, PET, CASA)"
        varchar20   effect_type      "NULL CHECK (HEAL_HP, GRANT_XP)"
        int         effect_value     "NULL CHECK (effect_value IS NULL OR effect_value > 0)"
    }

    INVENTORY {
        serial      id_inventory  PK  "Auto-incremento"
        int         id_item       FK  "NOT NULL (UNIQUE c/ id_account)"
        int         id_account    FK  "NOT NULL (UNIQUE c/ id_item)"
        int         quantity          "NOT NULL DEFAULT 1 CHECK (quantity >= 1)"
        boolean     equipped          "NOT NULL DEFAULT FALSE"
        timestamp   acquired_at       "NOT NULL DEFAULT NOW()"
    }

    ACCOMPLISH {
        serial      id_accomplish PK  "Auto-incremento — histórico por evento"
        int         id_quest      FK  "NOT NULL"
        int         id_account    FK  "NOT NULL"
        varchar20   status            "NOT NULL DEFAULT PENDING CHECK (status IN PENDING/COMPLETED/FAILED)"
        int         xp_earned         "NOT NULL DEFAULT 0"
        int         gc_earned         "NOT NULL DEFAULT 0"
        int         hp_lost           "NOT NULL DEFAULT 0"
        timestamp   created_at        "NOT NULL DEFAULT NOW()"
        timestamp   completed_at      "NULL"
        timestamp   failed_at         "NULL"
    }

    ACCOUNT     ||--o{ AREA        : "cria customizadas (opcional)"
    AREA        ||--o{ QUEST       : "classifica (id_area)"
    ACCOUNT     ||--o{ QUEST       : "cria (opcional)"
    ACCOUNT     ||--o{ ACCOMPLISH  : "id_account"
    QUEST       ||--o{ ACCOMPLISH  : "id_quest"
    QUEST       ||--o| ITEM        : "id_quest"
    ACCOUNT     ||--o{ INVENTORY   : "id_account"
    ITEM        ||--o{ INVENTORY   : "id_item"
```

---

## ENUMs (persistidos como `VARCHAR` + `CHECK` compatível com JPA `@Enumerated(EnumType.STRING)`)

```sql
-- class:                'GUERREIRO' (-20% dano ao falhar), 'MAGO' (+20% XP em área 'estudos'), 'LADINO' (+20% GC ao concluir)
-- difficulty:           'NOVATO' (10 XP / 5 GC / -10 HP), 'VETERANO' (30 XP / 15 GC / -15 HP), 'LENDARIO' (100 XP / 50 GC / -25 HP; API aceita/retorna 'LENDÁRIO')
-- mission_type:         'HABITO' (múltiplas conclusões/dia, sem falha), 'DIARIA' (1x/dia, falha automática por dia não cumprido), 'AFAZER' (1x única)
-- area.color:           'ROSA', 'ROXO', 'AZUL', 'CIANO', 'VERDE', 'LIMA', 'LARANJA', 'CINZA', 'OUTROS'
-- status (Accomplish):  'PENDING', 'COMPLETED', 'FAILED'
-- type (Item):          'CONSUMIVEL', 'EQUIPAMENTO', 'ROUPA', 'CENARIO', 'PET', 'CASA'
-- slot (Item):          'CAPACETE', 'ARMADURA', 'CALCA', 'BOTA', 'ARMA', 'CENARIO', 'PET', 'CASA'
-- effect_type (Item):   'HEAL_HP', 'GRANT_XP'
```

---

## Script SQL Completo (`v2_db_init.sql`)

```sql
-- ─── TABELAS ─────────────────────────────────────────────────────

CREATE TABLE Account (
    id_account       SERIAL       PRIMARY KEY,
    username         VARCHAR(50)  NOT NULL UNIQUE,
    email            VARCHAR(255) NOT NULL UNIQUE,
    password         VARCHAR(255) NOT NULL,
    level            INT          NOT NULL DEFAULT 1,
    xp_amount        INT          NOT NULL DEFAULT 0,
    hp_amount        INT          NOT NULL DEFAULT 100,
    max_hp           INT          NOT NULL DEFAULT 100,
    gc_amount        INT          NOT NULL DEFAULT 0,
    class            VARCHAR(20)  NOT NULL CHECK (class IN ('GUERREIRO', 'MAGO', 'LADINO')),
    last_daily_check DATE,
    is_premium       BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE Area (
    id_area    SERIAL       PRIMARY KEY,
    slug       VARCHAR(50)  NOT NULL,
    label      VARCHAR(50)  NOT NULL,
    color      VARCHAR(20)  NOT NULL CHECK (color IN ('ROSA', 'ROXO', 'AZUL', 'CIANO', 'VERDE', 'LIMA', 'LARANJA', 'CINZA', 'OUTROS')),
    hint       VARCHAR(255),
    is_custom  BOOLEAN      NOT NULL DEFAULT TRUE,
    id_account INT
);

CREATE TABLE Quest (
    id_quest     SERIAL       PRIMARY KEY,
    title        VARCHAR(100) NOT NULL,
    description  VARCHAR(500),
    xp_reward    INT          NOT NULL DEFAULT 0,
    gc_amount    INT          NOT NULL DEFAULT 0,
    difficulty   VARCHAR(20)  NOT NULL CHECK (difficulty IN ('NOVATO', 'VETERANO', 'LENDARIO')),
    mission_type VARCHAR(20)  NOT NULL DEFAULT 'AFAZER' CHECK (mission_type IN ('HABITO', 'DIARIA', 'AFAZER')),
    due_date     DATE,
    id_area      INT          NOT NULL,
    id_account   INT,
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE Item (
    id_item      SERIAL       PRIMARY KEY,
    slug         VARCHAR(60)  NOT NULL UNIQUE,
    id_quest     INT,
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(255),
    icon         VARCHAR(255),
    sprite       VARCHAR(60),
    gc_price     INT          NOT NULL CHECK (gc_price >= 0),
    type         VARCHAR(20)  NOT NULL CHECK (type IN ('CONSUMIVEL', 'EQUIPAMENTO', 'ROUPA', 'CENARIO', 'PET', 'CASA')),
    slot         VARCHAR(20)  CHECK (slot IN ('CAPACETE', 'ARMADURA', 'CALCA', 'BOTA', 'ARMA', 'CENARIO', 'PET', 'CASA')),
    effect_type  VARCHAR(20)  CHECK (effect_type IN ('HEAL_HP', 'GRANT_XP')),
    effect_value INT          CHECK (effect_value IS NULL OR effect_value > 0)
);

CREATE TABLE Inventory (
    id_inventory SERIAL    PRIMARY KEY,
    id_item      INT       NOT NULL,
    id_account   INT       NOT NULL,
    quantity     INT       NOT NULL DEFAULT 1 CHECK (quantity >= 1),
    equipped     BOOLEAN   NOT NULL DEFAULT FALSE,
    acquired_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_inventory_account_item UNIQUE (id_account, id_item)
);

CREATE TABLE Accomplish (
    id_accomplish SERIAL      PRIMARY KEY,
    id_quest      INT         NOT NULL,
    id_account    INT         NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    xp_earned     INT         NOT NULL DEFAULT 0,
    gc_earned     INT         NOT NULL DEFAULT 0,
    hp_lost       INT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMP   NOT NULL DEFAULT NOW(),
    completed_at  TIMESTAMP,
    failed_at     TIMESTAMP
);

-- ─── FOREIGN KEYS ────────────────────────────────────────────────

ALTER TABLE Area
    ADD CONSTRAINT fk_area_account
    FOREIGN KEY (id_account) REFERENCES Account (id_account)
    ON DELETE CASCADE;

ALTER TABLE Quest
    ADD CONSTRAINT fk_quest_area
    FOREIGN KEY (id_area) REFERENCES Area (id_area)
    ON DELETE RESTRICT;

ALTER TABLE Quest
    ADD CONSTRAINT fk_quest_account
    FOREIGN KEY (id_account) REFERENCES Account (id_account)
    ON DELETE CASCADE;

ALTER TABLE Item
    ADD CONSTRAINT fk_item_quest
    FOREIGN KEY (id_quest) REFERENCES Quest (id_quest)
    ON DELETE SET NULL;

ALTER TABLE Inventory
    ADD CONSTRAINT fk_inventory_item
    FOREIGN KEY (id_item) REFERENCES Item (id_item)
    ON DELETE CASCADE;

ALTER TABLE Inventory
    ADD CONSTRAINT fk_inventory_account
    FOREIGN KEY (id_account) REFERENCES Account (id_account)
    ON DELETE CASCADE;

ALTER TABLE Accomplish
    ADD CONSTRAINT fk_accomplish_quest
    FOREIGN KEY (id_quest) REFERENCES Quest (id_quest)
    ON DELETE CASCADE;

ALTER TABLE Accomplish
    ADD CONSTRAINT fk_accomplish_account
    FOREIGN KEY (id_account) REFERENCES Account (id_account)
    ON DELETE CASCADE;

-- ─── ÍNDICES E UNICIDADE ─────────────────────────────────────────

CREATE UNIQUE INDEX uq_area_default_slug          ON Area (LOWER(slug)) WHERE id_account IS NULL;
CREATE UNIQUE INDEX uq_area_account_slug          ON Area (id_account, LOWER(slug)) WHERE id_account IS NOT NULL;
CREATE INDEX        idx_area_account              ON Area (id_account);
CREATE INDEX        idx_quest_account             ON Quest (id_account);
CREATE INDEX        idx_quest_area                ON Quest (id_area);
CREATE INDEX        idx_quest_mission_type        ON Quest (mission_type);
CREATE INDEX        idx_item_quest                ON Item (id_quest);
CREATE INDEX        idx_item_slot                 ON Item (slot);
CREATE INDEX        idx_inventory_account         ON Inventory (id_account);
CREATE INDEX        idx_inventory_item            ON Inventory (id_item);
CREATE INDEX        idx_accomplish_account        ON Accomplish (id_account);
CREATE INDEX        idx_accomplish_status         ON Accomplish (id_account, status);
CREATE INDEX        idx_accomplish_quest_history  ON Accomplish (id_account, id_quest, completed_at DESC);
CREATE INDEX        idx_accomplish_failed_history ON Accomplish (id_account, id_quest, failed_at DESC);

-- ─── SEED (áreas padrão do sistema) ──────────────────────────────

INSERT INTO Area (slug, label, color, hint, is_custom, id_account) VALUES
    ('saude',    'Saúde',    'ROSA',    'Corpo e mente: exercício, sono, alimentação, água.', false, NULL),
    ('estudos',  'Estudos',  'ROXO',    'Aulas, leituras, cursos e revisões.', false, NULL),
    ('trabalho', 'Trabalho', 'AZUL',    'Entregas, reuniões e tarefas que costumam ficar para depois.', false, NULL),
    ('casa',     'Casa',     'CIANO',   'Limpeza, compras, contas da casa e consertos.', false, NULL),
    ('financas', 'Finanças', 'VERDE',   'Gastos, economias e contas a pagar.', false, NULL),
    ('lazer',    'Lazer',    'LARANJA', 'Hobbies, amigos e descanso. Também conta como missão.', false, NULL),
    ('outros',   'Outros',   'OUTROS',  'Missões sem área.', false, NULL);

-- ─── SEED (catálogo inicial de itens) ────────────────────────────

INSERT INTO Item (slug, name, description, icon, sprite, gc_price, type, slot, effect_type, effect_value) VALUES
    ('pocao_hp_1',         'Poção HP',            'Restaura 20 HP instantaneamente ao ser usada.',                      '/ui/pocao.png',          NULL,               50,  'CONSUMIVEL',  NULL,       'HEAL_HP',  20),
    ('pergaminho_xp_1',    'Pergaminho de XP',     'Concede 50 XP ao ser usado.',                                       '/ui/pergaminho.png',     NULL,               150, 'CONSUMIVEL',  NULL,       'GRANT_XP', 50),
    ('calca_viajante_1',   'Calça de viajante',    'Tecido verde e resistente para longas caminhadas.',                 NULL,                     'calca_viajante',   120, 'ROUPA',       'CALCA',    NULL,       NULL),
    ('casa_nova_1',        'Casa Nova',            'Um lar aconchegante para descansar após as missões.',               '/banners/banner_casa.png', NULL,             150, 'CASA',        'CASA',     NULL,       NULL),
    ('botas_couro_1',      'Botas de couro',       'Para quem não para de andar.',                                      NULL,                     'botas_couro',      150, 'EQUIPAMENTO', 'BOTA',     NULL,       NULL),
    ('escudo_madeira_1',   'Escudo de madeira',    'Proteção básica feita de carvalho.',                                '/ui/escudo.png',         'escudo_madeira',   200, 'EQUIPAMENTO', 'ARMADURA', NULL,       NULL),
    ('armadura_ancia_1',   'Armadura Anciã',       'Vestes encantadas de um herói esquecido.',                          NULL,                     NULL,               200, 'ROUPA',       'ARMADURA', NULL,       NULL),
    ('elmo_ferro_1',       'Elmo de ferro',        'Protege a cabeça e impõe respeito na guilda.',                      NULL,                     'elmo_ferro',       250, 'EQUIPAMENTO', 'CAPACETE', NULL,       NULL),
    ('chapeu_mago_1',      'Chapéu de mago',       'Pontudo, roxo e com estrelas. Não dá poderes, mas dá estilo.',      NULL,                     'chapeu_mago',      300, 'ROUPA',       'CAPACETE', NULL,       NULL),
    ('espada_curta_1',     'Espada curta',         'Uma lâmina leve para iniciantes.',                                  '/ui/espada.png',         'espada_curta',     350, 'EQUIPAMENTO', 'ARMA',     NULL,       NULL),
    ('cenario_floresta_1', 'Cenário: floresta',    'Céu aberto e árvores atrás do seu personagem.',                     NULL,                     'cenario_floresta', 400, 'CENARIO',     'CENARIO',  NULL,       NULL),
    ('cenario_taverna_1',  'Cenário: taverna',     'Paredes de madeira e uma janela acesa.',                            NULL,                     'cenario_taverna',  400, 'CENARIO',     'CENARIO',  NULL,       NULL),
    ('pet_slime_1',        'Slime de estimação',   'Pequeno, verde e sempre ao seu lado.',                              NULL,                     'pet_slime',        500, 'PET',         'PET',      NULL,       NULL),
    ('dragao_filhote_1',   'Dragão Filhote',       'Um companheiro leal que solta faíscas.',                            NULL,                     NULL,               500, 'PET',         'PET',      NULL,       NULL);
```

---

## Regras de Negócio Implementadas

| Regra | Implementação |
|-------|--------------|
| Áreas padrão globais e áreas customizadas | 7 áreas padrão (`id_account IS NULL`); usuários gratuitos têm até 3 áreas customizadas (`is_premium = false`) |
| Exclusão de área preserva missões | Missões vinculadas são reatribuídas à área `'outros'` antes da exclusão da área |
| Tipos de missão | `HABITO` (repetições livres no dia, sem falha), `DIARIA` (1 conclusão por dia e punição por dias perdidos via `last_daily_check`), `AFAZER` (conclusão única, aceita `due_date`) |
| Histórico de execuções e Undo | `Accomplish` usa `id_accomplish` como PK substituta, registrando `hp_lost` e permitindo desfazer conclusões via `/undo` |
| Regra de morte combinada (`hp <= 0`) | Perde 1 nível (mínimo nível 1), zera `xp_amount`, restaura `hp_amount = max_hp` e reduz `gc_amount` em 25% |
| Catálogo, slots e consumíveis | `Item` suporta 6 tipos (`CONSUMIVEL`, `EQUIPAMENTO`, `ROUPA`, `CENARIO`, `PET`, `CASA`), 8 slots de equipamento e efeitos (`HEAL_HP`, `GRANT_XP`) |
| Unicidade × empilhamento no inventário | `Inventory` mantém `UNIQUE (id_account, id_item)` com `quantity`: apenas consumíveis empilham ao comprar e são usados via `/use`; itens equipáveis são únicos por usuário e equipados por `slot` |
| Um item pode ser recompensa de no máximo uma quest | `id_quest` em `Item` é FK nullable (0,1) |
| Deletar account remove áreas customizadas, missões privadas, inventário e histórico | `ON DELETE CASCADE` |
| Deletar quest não deleta o item recompensa | `ON DELETE SET NULL` |
| Senhas nunca em texto plano | Hash bcrypt no backend |
