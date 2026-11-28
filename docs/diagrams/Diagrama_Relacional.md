# DER Relacional — Level-Up (v2)

Diagrama Relacional com tipos de dados, chaves primárias, estrangeiras e modelo histórico de execução das missões (`v2_db_init.sql`).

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
        serial      id_item   PK  "Auto-incremento"
        int         id_quest  FK  "NULL — recompensa opcional"
        varchar100  name          "NOT NULL"
        int         gc_price      "NOT NULL"
        varchar20   type          "NOT NULL CHECK (PET, CASA, ROUPA, EQUIPAMENTO)"
    }

    INVENTORY {
        serial      id_inventory  PK  "Auto-incremento"
        int         id_item       FK  "NOT NULL"
        int         id_account    FK  "NOT NULL"
        boolean     equipped          "DEFAULT FALSE"
        timestamp   acquired_at       "DEFAULT NOW()"
    }

    ACCOMPLISH {
        serial      id_accomplish PK  "Auto-incremento — histórico por evento"
        int         id_quest      FK  "NOT NULL"
        int         id_account    FK  "NOT NULL"
        varchar20   status            "NOT NULL DEFAULT PENDING CHECK (PENDING, COMPLETED, FAILED)"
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
-- type (Item):          'PET', 'CASA', 'ROUPA', 'EQUIPAMENTO'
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
    id_item     SERIAL          PRIMARY KEY,
    id_quest    INT,
    name        VARCHAR(100)    NOT NULL,
    gc_price    INT             NOT NULL,
    type        VARCHAR(20)     NOT NULL CHECK (type IN ('PET', 'CASA', 'ROUPA', 'EQUIPAMENTO'))
);

CREATE TABLE Inventory (
    id_inventory    SERIAL      PRIMARY KEY,
    id_item         INT         NOT NULL,
    id_account      INT         NOT NULL,
    equipped        BOOLEAN     DEFAULT FALSE,
    acquired_at     TIMESTAMP   DEFAULT NOW()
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
CREATE INDEX        idx_inventory_account         ON Inventory (id_account);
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
| Um item pode ser recompensa de no máximo uma quest | `id_quest` em `Item` é FK nullable (0,1) |
| Deletar account remove áreas customizadas, missões privadas, inventário e histórico | `ON DELETE CASCADE` |
| Deletar quest não deleta o item recompensa | `ON DELETE SET NULL` |
| Senhas nunca em texto plano | Hash bcrypt no backend |
