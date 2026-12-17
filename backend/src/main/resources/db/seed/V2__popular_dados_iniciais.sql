-- Carga de desenvolvimento. Os UUIDs são fixos para uso em endpoints.http.
INSERT INTO empresa (id, razao_social, nome_fantasia, cnpj)
VALUES ('00000000-0000-4000-8000-000000000001', 'Casa do Bairro Utilidades Ltda.', 'Casa do Bairro', '00000000000191')
ON CONFLICT (id) DO NOTHING;

INSERT INTO filial (id, empresa_id, nome)
VALUES
    ('00000000-0000-4000-8000-000000000101', '00000000-0000-4000-8000-000000000001', 'Matriz'),
    ('00000000-0000-4000-8000-000000000102', '00000000-0000-4000-8000-000000000001', 'Filial 2')
ON CONFLICT (id) DO NOTHING;

INSERT INTO pessoa (id, empresa_id, nome_completo, cpf_cnpj, tipo_papel)
SELECT pessoa.id, '00000000-0000-4000-8000-000000000001', pessoa.nome, pessoa.documento, pessoa.papel
FROM (VALUES
    ('00000000-0000-4000-8000-000000000201'::uuid, 'Distribuidora Avenida Ltda.', '00000000000272', 'FORNECEDOR'),
    ('00000000-0000-4000-8000-000000000202', 'Atacado Boa Praça Ltda.', '00000000000353', 'FORNECEDOR'),
    ('00000000-0000-4000-8000-000000000203', 'Ana Ribeiro', NULL, 'CLIENTE'),
    ('00000000-0000-4000-8000-000000000204', 'Carlos Nascimento', NULL, 'CLIENTE'),
    ('00000000-0000-4000-8000-000000000205', 'Júlia Almeida', NULL, 'FUNCIONARIO'),
    ('00000000-0000-4000-8000-000000000206', 'Rafael Lima', NULL, 'FUNCIONARIO'),
    ('00000000-0000-4000-8000-000000000207', 'Marina Souza', NULL, 'FUNCIONARIO')
) AS pessoa(id, nome, documento, papel)
ON CONFLICT (id) DO NOTHING;

-- Senha de desenvolvimento das três contas: MegaErpDev@123.
INSERT INTO utilizador (id, pessoa_id, email_login, senha_hash, perfil_acesso, ativo)
VALUES
    ('00000000-0000-4000-8000-000000000301', '00000000-0000-4000-8000-000000000205',
     'admin@megaerp.com', '$2a$10$dCTHY0AjDXe6B45doWK80.tx7r4cSF2bCa9zGRIAMimX6O8i/C.OS', 'ADMIN', TRUE),
    ('00000000-0000-4000-8000-000000000302', '00000000-0000-4000-8000-000000000206',
     'estoquista@megaerp.com', '$2a$10$VyUlygMAE.rXyR2tbcGcC.1GS.37KHKDylEUISnbPe119XyL0ioF.', 'STOCKIST', TRUE),
    ('00000000-0000-4000-8000-000000000303', '00000000-0000-4000-8000-000000000207',
     'caixa@megaerp.com', '$2a$10$yZ/t4PFTzijmF9IK07sCjOiW57ToXuP0DH9XKpxzcENytou/jJ.yO', 'CAIXA', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO terminal_caixa (id, filial_id, nome_identificador, ativo)
VALUES ('00000000-0000-4000-8000-000000000501', '00000000-0000-4000-8000-000000000101', 'Caixa 01 - Matriz', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO turno_caixa (id, terminal_caixa_id, utilizador_id, data_hora_abertura, saldo_inicial, saldo_calculado_sistema, status)
VALUES ('00000000-0000-4000-8000-000000000601', '00000000-0000-4000-8000-000000000501',
        '00000000-0000-4000-8000-000000000303', CURRENT_TIMESTAMP, 100.00, 100.00, 'ABERTO')
ON CONFLICT (id) DO NOTHING;

INSERT INTO categoria (id, empresa_id, nome)
SELECT ('00000000-0000-4000-8000-00000000040' || numero)::uuid, '00000000-0000-4000-8000-000000000001', nome
FROM (VALUES
    (1, 'Cozinha e Mesa'),
    (2, 'Limpeza e Lavanderia'),
    (3, 'Organização'),
    (4, 'Banho e Higiene'),
    (5, 'Papelaria'),
    (6, 'Ferramentas e Elétrica'),
    (7, 'Utilidades Gerais'),
    (8, 'Festas e Descartáveis')
) AS categorias(numero, nome)
ON CONFLICT (id) DO NOTHING;

WITH catalogo (numero, categoria, nome, unidade, preco, saldo) AS (
    VALUES
        (1, 2, 'Prendedor de roupa plástico 12 un', 'PCT', 6.90, 75),
        (2, 2, 'Esponja dupla face', 'UN', 1.99, 200),
        (3, 1, 'Pano de prato de algodão', 'UN', 7.90, 54),
        (4, 1, 'Pote hermético quadrado 500 ml', 'UN', 14.90, 2),
        (5, 3, 'Cabide plástico reforçado', 'UN', 3.50, 120),
        (6, 1, 'Copo americano de vidro 190 ml', 'UN', 3.99, 96),
        (7, 1, 'Ralador inox quatro faces', 'UN', 19.90, 28),
        (8, 1, 'Peneira plástica 12 cm', 'UN', 6.50, 42),
        (9, 1, 'Espátula de silicone 24 cm', 'UN', 11.90, 37),
        (10, 1, 'Colher de pau 30 cm', 'UN', 5.90, 65),
        (11, 1, 'Escorredor plástico de massas 24 cm', 'UN', 16.90, 25),
        (12, 1, 'Jarra plástica graduada 1 L', 'UN', 12.90, 32),
        (13, 1, 'Forma de gelo flexível 14 cubos', 'UN', 8.90, 52),
        (14, 1, 'Porta-tempero de vidro 80 ml', 'UN', 5.50, 84),
        (15, 1, 'Abridor de latas e garrafas', 'UN', 6.99, 45),
        (16, 1, 'Funil plástico 10 cm', 'UN', 3.90, 58),
        (17, 1, 'Prato de sobremesa de vidro 18 cm', 'UN', 8.50, 49),
        (18, 1, 'Tábua de corte plástica 30 cm', 'UN', 18.90, 33),
        (19, 1, 'Pegador de alimentos inox 23 cm', 'UN', 15.90, 31),
        (20, 2, 'Saco de lixo 50 L 20 un', 'PCT', 14.90, 82),
        (21, 2, 'Pano multiuso perfurado 5 un', 'PCT', 7.99, 90),
        (22, 2, 'Pano de chão alvejado 50 x 70 cm', 'UN', 8.90, 74),
        (23, 2, 'Luva de borracha para limpeza tamanho M', 'PCT', 9.90, 48),
        (24, 2, 'Escova de lavar roupas com alça', 'UN', 6.90, 53),
        (25, 2, 'Balde plástico com alça 10 L', 'UN', 19.90, 21),
        (26, 2, 'Rodo plástico 30 cm com cabo', 'UN', 16.90, 36),
        (27, 2, 'Vassoura de nylon para uso interno', 'UN', 22.90, 27),
        (28, 2, 'Pá de lixo com cabo curto', 'UN', 8.50, 44),
        (29, 2, 'Borrifador plástico 500 ml', 'UN', 9.50, 59),
        (30, 2, 'Tela protetora para ralo 3 un', 'PCT', 4.99, 88),
        (31, 2, 'Escova lava-garrafas 32 cm', 'UN', 8.90, 34),
        (32, 3, 'Caixa organizadora transparente 5 L', 'UN', 24.90, 24),
        (33, 3, 'Cesto organizador vazado 25 cm', 'UN', 13.90, 40),
        (34, 3, 'Divisória ajustável para gaveta', 'UN', 12.90, 3),
        (35, 3, 'Gancho adesivo pequeno 4 un', 'PCT', 6.90, 126),
        (36, 3, 'Porta-sapatos plástico empilhável', 'UN', 14.90, 48),
        (37, 3, 'Organizador de cabos em silicone 3 un', 'PCT', 8.90, 67),
        (38, 3, 'Caixa organizadora com divisórias pequenas', 'UN', 19.90, 44),
        (39, 3, 'Saco a vácuo para roupas 60 x 80 cm', 'UN', 21.90, 26),
        (40, 3, 'Envelope plástico organizador A4', 'UN', 3.50, 100),
        (41, 3, 'Suporte adesivo para vassoura', 'UN', 8.90, 53),
        (42, 3, 'Cesto flexível com alças 12 L', 'UN', 29.90, 17),
        (43, 3, 'Organizador plástico de talheres 5 divisórias', 'UN', 18.90, 35),
        (44, 4, 'Escova sanitária com suporte', 'UN', 14.90, 35),
        (45, 4, 'Saboneteira plástica com tampa', 'UN', 5.90, 70),
        (46, 4, 'Porta-escovas de dentes com tampa', 'UN', 8.50, 49),
        (47, 4, 'Copo de banheiro translúcido 250 ml', 'UN', 4.50, 91),
        (48, 4, 'Touca de banho reutilizável', 'UN', 4.99, 93),
        (49, 4, 'Esponja de banho de nylon', 'UN', 6.50, 64),
        (50, 4, 'Tapete antiderrapante para box 40 x 60 cm', 'UN', 29.90, 19),
        (51, 4, 'Dispenser para sabonete líquido 300 ml', 'UN', 16.90, 45),
        (52, 4, 'Pente de plástico com dentes largos', 'UN', 3.99, 74),
        (53, 4, 'Espelho de bolsa redondo 7 cm', 'UN', 6.90, 3),
        (54, 4, 'Frasco de viagem com válvula 80 ml', 'UN', 7.50, 56),
        (55, 5, 'Caneta esferográfica azul 1 mm', 'UN', 1.99, 180),
        (56, 5, 'Lápis grafite HB 3 un', 'PCT', 4.50, 145),
        (57, 5, 'Borracha branca escolar 2 un', 'PCT', 3.90, 121),
        (58, 5, 'Apontador escolar com depósito', 'UN', 4.90, 83),
        (59, 5, 'Régua transparente 30 cm', 'UN', 3.50, 74),
        (60, 5, 'Tesoura escolar sem ponta 13 cm', 'UN', 6.90, 69),
        (61, 5, 'Cola em bastão 20 g', 'UN', 6.50, 100),
        (62, 5, 'Caderno brochura pautado 48 folhas', 'UN', 7.90, 92),
        (63, 5, 'Bloco adesivo amarelo 76 x 76 mm', 'UN', 6.99, 61),
        (64, 5, 'Marcador de texto amarelo', 'UN', 4.90, 78),
        (65, 5, 'Pasta plástica com elástico A4', 'UN', 6.90, 58),
        (66, 5, 'Clipes galvanizados nº 2 100 un', 'CX', 5.50, 63),
        (67, 6, 'Fita isolante preta 5 m', 'UN', 5.90, 96),
        (68, 6, 'Extensão elétrica 10 A 3 m', 'UN', 49.90, 14),
        (69, 6, 'Chave de fenda 3/16 x 4 pol', 'UN', 10.90, 37),
        (70, 6, 'Chave Phillips nº 1 100 mm', 'UN', 11.90, 30),
        (71, 6, 'Trena compacta 3 m', 'UN', 14.90, 34),
        (72, 6, 'Estilete com trava 18 mm', 'UN', 7.50, 72),
        (73, 6, 'Abraçadeira de nylon 200 mm 20 un', 'PCT', 7.90, 110),
        (74, 6, 'Fita veda-rosca 18 mm x 10 m', 'UN', 4.90, 80),
        (75, 6, 'Lâmpada LED bivolt 9 W', 'UN', 9.90, 63),
        (76, 6, 'Pilha alcalina AA 2 un', 'PCT', 12.90, 88),
        (77, 6, 'Plugue macho 2P+T 10 A', 'UN', 7.90, 57),
        (78, 6, 'Alicate universal 6 pol', 'UN', 34.90, 10),
        (79, 7, 'Sacola reutilizável dobrável', 'UN', 8.90, 84),
        (80, 7, 'Porta-comprimidos semanal', 'UN', 7.90, 47),
        (81, 7, 'Chaveiro com argola e etiqueta 5 un', 'PCT', 5.90, 76),
        (82, 7, 'Rolo adesivo tira-pelos 30 folhas', 'UN', 12.90, 42),
        (83, 7, 'Corda de varal revestida 10 m', 'UN', 9.90, 51),
        (84, 7, 'Kit de costura de bolso', 'UN', 9.50, 38),
        (85, 7, 'Feltro autoadesivo para móveis 16 un', 'PCT', 6.90, 68),
        (86, 7, 'Cadeado de latão 20 mm', 'UN', 16.90, 26),
        (87, 7, 'Capa de chuva descartável adulto', 'UN', 8.90, 55),
        (88, 7, 'Suporte de mesa dobrável para celular', 'UN', 13.90, 32),
        (89, 7, 'Garrafa plástica com alça 700 ml', 'UN', 18.90, 39),
        (90, 8, 'Copo descartável 200 ml 100 un', 'PCT', 12.90, 102),
        (91, 8, 'Prato descartável 15 cm 10 un', 'PCT', 5.90, 92),
        (92, 8, 'Guardanapo de papel 20 x 20 cm 50 un', 'PCT', 3.99, 156),
        (93, 8, 'Garfo descartável para sobremesa 50 un', 'PCT', 7.90, 60),
        (94, 8, 'Canudo de papel listrado 20 un', 'PCT', 6.90, 46),
        (95, 8, 'Balão colorido nº 7 25 un', 'PCT', 8.90, 109),
        (96, 8, 'Vela de aniversário colorida 12 un', 'PCT', 5.90, 73),
        (97, 8, 'Toalha plástica de mesa 1,4 x 2,2 m', 'UN', 8.50, 43),
        (98, 8, 'Embalagem de papel para pipoca 25 un', 'PCT', 7.90, 56),
        (99, 8, 'Forma de papel para brigadeiro nº 5 100 un', 'PCT', 4.90, 115),
        (100, 8, 'Papel alumínio 30 cm x 4 m', 'UN', 6.99, 2)
),
referencias AS (
    SELECT catalogo.*,
           lpad(numero::text, 4, '0') AS sufixo,
           ('00000000-0000-4000-8000-00000001' || lpad(numero::text, 4, '0'))::uuid AS item_id,
           '78910000' || lpad(numero::text, 4, '0') AS base_ean
    FROM catalogo
),
produtos_inseridos AS (
    INSERT INTO item (id, empresa_id, categoria_id, tipo, sku, codigo_barras, nome,
                      preco_venda_padrao, custo_medio_ponderado, controla_estoque,
                      controla_lote, unidade_medida, estoque_minimo)
    SELECT item_id,
           '00000000-0000-4000-8000-000000000001',
           ('00000000-0000-4000-8000-00000000040' || categoria)::uuid,
           'PRODUTO',
           'UTIL-' || sufixo,
           base_ean || digito.verificador,
           nome,
           preco,
           round(preco * 0.62, 2),
           TRUE,
           FALSE,
           unidade,
           5
    FROM referencias
    -- Pesos 1 e 3 alternados, da esquerda para a direita, nos 12 dígitos do EAN.
    CROSS JOIN LATERAL (
        SELECT (10 - sum(substr(base_ean, posicao, 1)::int *
                         CASE WHEN posicao % 2 = 0 THEN 3 ELSE 1 END) % 10) % 10 AS verificador
        FROM generate_series(1, 12) AS digitos(posicao)
    ) AS digito
    ON CONFLICT (id) DO NOTHING
    RETURNING id
)
INSERT INTO estoque_filial (id, filial_id, item_id, saldo_atual)
SELECT ('00000000-0000-4000-8000-00000002' || referencias.sufixo)::uuid,
       '00000000-0000-4000-8000-000000000101',
       produtos_inseridos.id,
       referencias.saldo
FROM produtos_inseridos
JOIN referencias ON referencias.item_id = produtos_inseridos.id
ON CONFLICT (id) DO NOTHING;
