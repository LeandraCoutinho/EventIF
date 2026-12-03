CREATE TABLE perfil (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    nome VARCHAR(40) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_perfil_nome UNIQUE (nome)
);

CREATE TABLE usuario (
    id    BIGINT       NOT NULL AUTO_INCREMENT,
    nome  VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    senha VARCHAR(100) NOT NULL,
    ativo BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_email UNIQUE (email)
);

CREATE TABLE usuario_perfil (
    usuario_id BIGINT NOT NULL,
    perfil_id  BIGINT NOT NULL,
    PRIMARY KEY (usuario_id, perfil_id),
    CONSTRAINT fk_up_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT fk_up_perfil  FOREIGN KEY (perfil_id)  REFERENCES perfil (id)  ON DELETE CASCADE
);

CREATE TABLE categoria (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    nome VARCHAR(80) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categoria_nome UNIQUE (nome)
);

CREATE TABLE evento (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    titulo         VARCHAR(160) NOT NULL,
    descricao      TEXT         NOT NULL,
    local          VARCHAR(160) NOT NULL,
    data_inicio    DATE         NOT NULL,
    data_fim       DATE         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    categoria_id   BIGINT       NOT NULL,
    organizador_id BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_evento_categoria   FOREIGN KEY (categoria_id)   REFERENCES categoria (id),
    CONSTRAINT fk_evento_organizador FOREIGN KEY (organizador_id) REFERENCES usuario (id)
);

CREATE TABLE atividade (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    titulo        VARCHAR(160) NOT NULL,
    tipo          VARCHAR(20)  NOT NULL,
    ministrante   VARCHAR(120) NOT NULL,
    inicio        DATETIME     NOT NULL,
    fim           DATETIME     NOT NULL,
    carga_horaria INT          NOT NULL,
    vagas         INT          NOT NULL,
    evento_id     BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_atividade_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE
);

CREATE TABLE inscricao (
    id           BIGINT   NOT NULL AUTO_INCREMENT,
    data_hora    DATETIME NOT NULL,
    presente     BOOLEAN  NOT NULL DEFAULT FALSE,
    usuario_id   BIGINT   NOT NULL,
    atividade_id BIGINT   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_inscricao_usuario_atividade UNIQUE (usuario_id, atividade_id),
    CONSTRAINT fk_inscricao_usuario   FOREIGN KEY (usuario_id)   REFERENCES usuario (id)   ON DELETE CASCADE,
    CONSTRAINT fk_inscricao_atividade FOREIGN KEY (atividade_id) REFERENCES atividade (id) ON DELETE CASCADE
);

INSERT INTO perfil (nome) VALUES ('ROLE_PARTICIPANTE');
INSERT INTO perfil (nome) VALUES ('ROLE_ORGANIZADOR');
INSERT INTO perfil (nome) VALUES ('ROLE_ADMIN');
