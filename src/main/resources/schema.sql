CREATE TABLE IF NOT EXISTS equipamento (
    patrimonio VARCHAR(24) PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    categoria VARCHAR(50) NOT NULL,
    estado VARCHAR(16) NOT NULL DEFAULT 'DISPONIVEL',
    responsavel VARCHAR(80),
    CHECK (estado IN ('DISPONIVEL', 'EM_USO', 'MANUTENCAO')),
    CHECK ((estado = 'EM_USO') = (responsavel IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS evento (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patrimonio VARCHAR(24) NOT NULL,
    acao VARCHAR(24) NOT NULL,
    detalhe VARCHAR(160) NOT NULL,
    instante TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (patrimonio) REFERENCES equipamento(patrimonio),
    INDEX linha_do_tempo (patrimonio, id)
);
