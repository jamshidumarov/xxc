-- Boshlang'ich sxema (avval Hibernate ddl-auto=update yaratgan sxema bilan bir xil).
-- Mavjud bazada bu fayl ishlamaydi: baseline-on-migrate uni V1 deb belgilaydi.

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE products (
    id              UUID PRIMARY KEY,
    name_uz         VARCHAR(200) NOT NULL,
    name_ru         VARCHAR(200),
    name_en         VARCHAR(200),
    description_uz  TEXT,
    description_ru  TEXT,
    description_en  TEXT,
    category        VARCHAR(50)  NOT NULL,
    price           INTEGER,
    currency        VARCHAR(10),
    availability    VARCHAR(20)  NOT NULL,
    is_custom_order BOOLEAN      NOT NULL,
    dimensions      VARCHAR(100),
    weight          VARCHAR(50),
    material        VARCHAR(200),
    is_active       BOOLEAN      NOT NULL,
    created_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE product_images (
    id            UUID PRIMARY KEY,
    product_id    UUID    NOT NULL REFERENCES products (id),
    url           TEXT    NOT NULL,
    cloudinary_id VARCHAR(255),
    is_primary    BOOLEAN NOT NULL,
    sort_order    INTEGER NOT NULL,
    created_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE portfolio_items (
    id             UUID PRIMARY KEY,
    title_uz       VARCHAR(200) NOT NULL,
    title_ru       VARCHAR(200),
    title_en       VARCHAR(200),
    category       VARCHAR(50)  NOT NULL,
    description_uz TEXT,
    description_ru TEXT,
    description_en TEXT,
    year           INTEGER,
    is_featured    BOOLEAN      NOT NULL,
    is_active      BOOLEAN      NOT NULL,
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE portfolio_images (
    id            UUID PRIMARY KEY,
    portfolio_id  UUID    NOT NULL REFERENCES portfolio_items (id),
    url           TEXT    NOT NULL,
    cloudinary_id VARCHAR(255),
    is_primary    BOOLEAN NOT NULL,
    sort_order    INTEGER NOT NULL
);

CREATE TABLE certificates (
    id             UUID PRIMARY KEY,
    title_uz       VARCHAR(300) NOT NULL,
    title_ru       VARCHAR(300),
    title_en       VARCHAR(300),
    description_uz TEXT,
    description_ru TEXT,
    description_en TEXT,
    year           INTEGER,
    issued_by      VARCHAR(200),
    image_url      TEXT,
    cloudinary_id  VARCHAR(255),
    type           VARCHAR(50)  NOT NULL,
    is_active      BOOLEAN      NOT NULL,
    sort_order     INTEGER      NOT NULL,
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE contacts (
    id                UUID PRIMARY KEY,
    name              VARCHAR(200) NOT NULL,
    phone             VARCHAR(20)  NOT NULL,
    email             VARCHAR(200),
    type              VARCHAR(50)  NOT NULL,
    message           TEXT,
    status            VARCHAR(20)  NOT NULL,
    telegram_notified BOOLEAN      NOT NULL,
    created_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE contact_attachments (
    id            UUID PRIMARY KEY,
    contact_id    UUID NOT NULL REFERENCES contacts (id),
    url           TEXT NOT NULL,
    cloudinary_id VARCHAR(255)
);
