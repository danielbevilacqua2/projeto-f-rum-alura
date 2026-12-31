CREATE TABLE topicos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    titulo VARCHAR(200) NOT NULL,
    mensagem TEXT NOT NULL,
    curso VARCHAR(120) NOT NULL,
    status VARCHAR(30) NOT NULL,
    data_criacao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    autor_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_topicos_autor FOREIGN KEY (autor_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE INDEX idx_topicos_curso ON topicos (curso);
CREATE INDEX idx_topicos_data_criacao ON topicos (data_criacao);
CREATE INDEX idx_topicos_autor_id ON topicos (autor_id);
