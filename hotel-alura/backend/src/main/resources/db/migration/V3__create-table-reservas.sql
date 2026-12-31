CREATE TABLE reservas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    numero_reserva VARCHAR(20) NOT NULL,
    hospede_id BIGINT NOT NULL,
    data_entrada DATE NOT NULL,
    data_saida DATE NOT NULL,
    valor_diaria DECIMAL(10, 2) NOT NULL,
    valor_total DECIMAL(12, 2) NOT NULL,
    forma_pagamento VARCHAR(30) NOT NULL,
    usuario_id BIGINT NOT NULL,
    data_criacao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reservas PRIMARY KEY (id),
    CONSTRAINT uk_reservas_numero UNIQUE (numero_reserva),
    CONSTRAINT fk_reservas_hospede FOREIGN KEY (hospede_id) REFERENCES hospedes (id),
    CONSTRAINT fk_reservas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE INDEX idx_reservas_hospede_id ON reservas (hospede_id);
CREATE INDEX idx_reservas_data_entrada ON reservas (data_entrada);
