-- CivicConnect initial schema (compatible with MySQL 8.x and H2 MODE=MySQL)

CREATE TABLE departments (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    slug        VARCHAR(60)  NOT NULL,
    description VARCHAR(255) NULL,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_slug UNIQUE (slug),
    CONSTRAINT uk_departments_name UNIQUE (name)
);

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(80)  NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    department_id BIGINT       NULL,
    created_at    TIMESTAMP    NOT NULL,
    updated_at    TIMESTAMP    NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE INDEX idx_users_role ON users (role);
CREATE INDEX idx_users_department_id ON users (department_id);

CREATE TABLE complaints (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    ticket_id     VARCHAR(32)    NOT NULL,
    title         VARCHAR(120)   NOT NULL,
    description   VARCHAR(2000)  NULL,
    category      VARCHAR(32)    NOT NULL,
    status        VARCHAR(32)    NOT NULL,
    latitude      DECIMAL(10, 7) NOT NULL,
    longitude     DECIMAL(10, 7) NOT NULL,
    address       VARCHAR(255)   NULL,
    reporter_id   BIGINT         NOT NULL,
    department_id BIGINT         NOT NULL,
    resolved_at   TIMESTAMP      NULL,
    created_at    TIMESTAMP      NOT NULL,
    updated_at    TIMESTAMP      NOT NULL,
    CONSTRAINT pk_complaints PRIMARY KEY (id),
    CONSTRAINT uk_complaints_ticket_id UNIQUE (ticket_id),
    CONSTRAINT fk_complaints_reporter FOREIGN KEY (reporter_id) REFERENCES users (id),
    CONSTRAINT fk_complaints_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE INDEX idx_complaints_reporter_created ON complaints (reporter_id, created_at);
CREATE INDEX idx_complaints_status_category ON complaints (status, category);
CREATE INDEX idx_complaints_department_status ON complaints (department_id, status);
CREATE INDEX idx_complaints_created_at ON complaints (created_at);

CREATE TABLE complaint_images (
    complaint_id      BIGINT       NOT NULL,
    sort_order        INT          NOT NULL,
    stored_filename   VARCHAR(120) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type      VARCHAR(60)  NOT NULL,
    file_size         BIGINT       NOT NULL,
    CONSTRAINT pk_complaint_images PRIMARY KEY (complaint_id, sort_order),
    CONSTRAINT uk_complaint_images_stored_filename UNIQUE (stored_filename),
    CONSTRAINT fk_complaint_images_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id) ON DELETE CASCADE
);

CREATE TABLE complaint_status_history (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    complaint_id  BIGINT       NOT NULL,
    from_status   VARCHAR(32)  NULL,
    to_status     VARCHAR(32)  NOT NULL,
    note          VARCHAR(500) NULL,
    changed_by_id BIGINT       NOT NULL,
    created_at    TIMESTAMP    NOT NULL,
    CONSTRAINT pk_complaint_status_history PRIMARY KEY (id),
    CONSTRAINT fk_csh_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id) ON DELETE CASCADE,
    CONSTRAINT fk_csh_changed_by FOREIGN KEY (changed_by_id) REFERENCES users (id)
);

CREATE INDEX idx_csh_complaint_created ON complaint_status_history (complaint_id, created_at);
CREATE INDEX idx_csh_changed_by ON complaint_status_history (changed_by_id);
