INSERT INTO usuarios (nome, email, senha, role, ativo)
SELECT 'Gerente Hotel Alura', 'gerente@hotelalura.com', '$2a$10$WY6Pcf44IeW2UAVl0GSNHuEYqiEvtFHKdIVHlXIBiODGJKCST2nYC', 'GERENTE', TRUE
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM usuarios WHERE email = 'gerente@hotelalura.com'
);
