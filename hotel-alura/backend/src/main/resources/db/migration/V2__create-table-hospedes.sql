CREATE TABLE hospedes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    sobrenome VARCHAR(100) NOT NULL,
    data_nascimento DATE NOT NULL,
    nacionalidade VARCHAR(80) NOT NULL,
    telefone VARCHAR(30) NOT NULL,
    usuario_id BIGINT NOT NULL,
    data_criacao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_hospedes PRIMARY KEY (id),
    CONSTRAINT fk_hospedes_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_hospedes_sobrenome ON hospedes (sobrenome);
