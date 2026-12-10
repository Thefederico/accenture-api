CREATE TABLE IF NOT EXISTS franchises (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_franchises_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS branches (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    franchise_id BIGINT       NOT NULL,
    name         VARCHAR(150) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_branches_franchise
        FOREIGN KEY (franchise_id) REFERENCES franchises (id) ON DELETE CASCADE,
    CONSTRAINT uq_branches_franchise_name
        UNIQUE (franchise_id, name)
);

CREATE TABLE IF NOT EXISTS products (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    branch_id  BIGINT       NOT NULL,
    name       VARCHAR(150) NOT NULL,
    stock      INTEGER      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_products_branch
        FOREIGN KEY (branch_id) REFERENCES branches (id) ON DELETE CASCADE,
    CONSTRAINT uq_products_branch_name
        UNIQUE (branch_id, name),
    CONSTRAINT chk_products_stock_non_negative
        CHECK (stock >= 0)
);

-- Índices para FKs y para acelerar el endpoint de mayor stock por sucursal
CREATE INDEX IF NOT EXISTS idx_branches_franchise_id
    ON branches (franchise_id);

CREATE INDEX IF NOT EXISTS idx_products_branch_stock_desc
    ON products (branch_id, stock DESC, id ASC);
