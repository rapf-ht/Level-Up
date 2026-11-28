-- Schema v2 — Level-Up (Quests, Áreas da Vida, Histórico em Accomplish, Morte Combinada e Economia Base)
-- ENUMs representados como VARCHAR + CHECK para compatibilidade direta com JPA @Enumerated(EnumType.STRING)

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
    id_item  SERIAL       PRIMARY KEY,
    id_quest INT,
    gc_price INT          NOT NULL,
    name     VARCHAR(100) NOT NULL,
    type     VARCHAR(20)  NOT NULL CHECK (type IN ('PET', 'CASA', 'ROUPA', 'EQUIPAMENTO'))
);

CREATE TABLE Inventory (
    id_inventory SERIAL    PRIMARY KEY,
    id_item      INT       NOT NULL,
    id_account   INT       NOT NULL,
    equipped     BOOLEAN   DEFAULT FALSE,
    acquired_at  TIMESTAMP DEFAULT NOW()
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
