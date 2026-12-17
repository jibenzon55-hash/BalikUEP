-- All BalikUEP tables (SRS section 6.2), and match_checks, which remembers the latest AI check of a post.
-- Runs on every start, so each statement must be safe to repeat.
-- The collation is set here because MySQL and TiDB have different defaults,
-- and keyword search has to ignore upper and lower case on both.

CREATE TABLE IF NOT EXISTS users (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(190) NOT NULL,
    contact_number VARCHAR(20)  NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    role           VARCHAR(10)  NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS categories (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    name VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categories_name UNIQUE (name)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS items (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    owner_id              BIGINT        NOT NULL,
    category_id           BIGINT        NOT NULL,
    type                  VARCHAR(10)   NOT NULL,
    title                 VARCHAR(120)  NOT NULL,
    description           VARCHAR(2000) NOT NULL,
    location              VARCHAR(120)  NOT NULL,
    item_date             DATE          NOT NULL,
    photo_url             VARCHAR(500),
    photo_id              VARCHAR(200),
    verification_question VARCHAR(255),
    status                VARCHAR(10)   NOT NULL,
    hidden                BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at            DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_items_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT fk_items_category FOREIGN KEY (category_id) REFERENCES categories (id)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS claims (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    item_id         BIGINT       NOT NULL,
    claimant_id     BIGINT       NOT NULL,
    decided_by_id   BIGINT,
    answer          VARCHAR(500) NOT NULL,
    status          VARCHAR(10)  NOT NULL,
    decision_reason VARCHAR(255),
    created_at      DATETIME(6)  NOT NULL,
    decided_at      DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_claims_item FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_claimant FOREIGN KEY (claimant_id) REFERENCES users (id),
    CONSTRAINT fk_claims_decided_by FOREIGN KEY (decided_by_id) REFERENCES users (id)
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS matches (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    lost_item_id  BIGINT       NOT NULL,
    found_item_id BIGINT       NOT NULL,
    score         INT          NOT NULL,
    reason        VARCHAR(500) NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_matches_pair UNIQUE (lost_item_id, found_item_id),
    CONSTRAINT fk_matches_lost FOREIGN KEY (lost_item_id) REFERENCES items (id) ON DELETE CASCADE,
    CONSTRAINT fk_matches_found FOREIGN KEY (found_item_id) REFERENCES items (id) ON DELETE CASCADE
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS match_checks (
    item_id    BIGINT      NOT NULL,
    status     VARCHAR(10) NOT NULL,
    attempt    INT         NOT NULL,
    started_at DATETIME(6) NOT NULL,
    PRIMARY KEY (item_id),
    CONSTRAINT fk_match_checks_item FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE CASCADE
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
