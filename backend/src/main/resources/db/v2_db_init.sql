-- Schema v2 — Level-Up (Quests, Áreas da Vida, Histórico em Accomplish, Morte Combinada, Consumíveis e Slots de Equipamento)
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
