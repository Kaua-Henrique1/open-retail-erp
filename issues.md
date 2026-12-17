# Auditoria dos controllers do backend

Foram inspecionados os cinco controllers de stock, sales e infra, com 10 rotas ao todo. Sete têm implementação de aplicação ou persistência. Três retornam sucesso sem executar a operação anunciada: cadastro de produto, consulta de venda por ID e atualização de status da venda. A classificação é baseada em leitura estática do código. Nenhum arquivo foi editado, nenhum teste foi executado e nenhuma issue foi publicada.

Há um bloqueio de inicialização na árvore local: a migration rastreada V7__create_registro_idempotencia.sql e a migration não rastreada V8__popular_cadastros_iniciais.sql usam a mesma versão. Se ambas forem empacotadas, o Flyway rejeita a duplicidade. O perfil de testes usa H2 com Flyway desativado, portanto um mvn -B test bem-sucedido não comprova que as migrations rodam no PostgreSQL. Migration V7 rastreada · Migration V7 local · Perfil de testes

## Estoque (stock)

| Controller e rota | Comportamento verificado |
|---|---|
| ProdutoController · POST /api/v1/products | Aplica @Valid e devolve 201 com uma mensagem fixa. Não aciona caso de uso nem grava produto ou saldo. É a única rota de estoque sem @PreAuthorize, então a configuração atual exige apenas autenticação. |
| ProdutoController · GET /api/v1/products/ean/{barcode} | Consulta real via CasoDeUsoConsultaItem. Retorna ID, nome, EAN e preço. Ausência gera 404. Permite ADMIN, STOCKIST e CAIXA. |
| EntradaEstoqueController · POST /api/v1/stock/inbound/xml-preview | Lê o XML, cruza EANs e informa correspondências sem gravar estoque. Valida o arquivo no serviço e no adaptador XML. Permite ADMIN e STOCKIST. |
| EntradaEstoqueController · POST /api/v1/stock/inbound/confirm | Valida o corpo, atualiza saldos e grava movimentos de compra em transação. Usa o operador autenticado. Permite ADMIN e STOCKIST. |
| BaixaEstoqueController · POST /api/v1/stock/write-off | Valida o corpo, decrementa saldo e grava motivo e operador em transação. Retorna 404 para item ou saldo ausente e 422 para saldo insuficiente, item sem controle de estoque ou filial ambígua. Permite ADMIN e STOCKIST. |

ProdutoController · EntradaEstoqueController · BaixaEstoqueController

- Produto e categoria. Faltam persistência no cadastro de produto, listagem paginada e filtrada, detalhe por ID, edição e inativação. RequisicaoProdutoDTO recebe categoria como texto e quantidade inicial inteira sem restrição de valor mínimo. Item exige empresa e tipo, usa UUID de categoria e persiste saldos decimais por filial. A V3 cria um índice não único em EAN, embora a busca espere um único resultado. Categorias existem no domínio e no banco, sem API de cadastro ou consulta. Item e Categoria carecem de campo de inativação. Soft delete preserva as referências de produtos em movimentos, lotes e itens de venda e o vínculo histórico com a categoria. DTO de produto · Item · Índice de EAN
- Saldo, lotes e movimentações. Faltam consultas por ID e listagens filtradas e paginadas. A confirmação exige um ID de lote para item controlado, mas não verifica se o lote pertence ao item nem atualiza seu saldo. A baixa recebe quantidade inteira e não identifica lote. A confirmação ainda tem um TODO para validar filial, não valida o fornecedor informado e verifica duplicidade por consulta antes da gravação. Entrada e baixa leem e regravam saldo sem bloqueio ou versão visível, e a V1 não garante unicidade de (filial_id, item_id). Movimentos precisam permanecer disponíveis para auditoria, com correções por lançamento compensatório. Serviço de entrada · Serviço de baixa · Esquema de estoque
- Validação, erros e testes. As cinco rotas têm @Operation e @ApiResponses. XML inválido chega ao handler via BadRequestException. Documento duplicado e regras de item/lote na confirmação lançam IllegalStateException ou IllegalArgumentException sem mapeamento explícito. A documentação da confirmação precisa distinguir recurso ausente de violação de negócio. Há testes de serviço, controller e repositório para os fluxos existentes, com busca por EAN coberta no serviço. GlobalExceptionHandler · Testes de estoque

## Vendas (sales)

| Rota do VendaController | Comportamento verificado |
|---|---|
| POST /api/v1/sales | Valida o corpo, exige o cabeçalho Idempotency-Key, busca os itens, calcula preços pelo catálogo, valida a soma dos pagamentos e exige exatamente um turno aberto do operador. Persiste venda PENDENTE, itens, pagamentos e chave em transação. Não verifica nem baixa estoque e não confirma cobrança externa. |
| GET /api/v1/sales/{id} | Aceita UUID e retorna 200 sem corpo. Não consulta a venda nem produz o 404 documentado. |
| PATCH /api/v1/sales/{id}/status | Valida o corpo com StatusVenda e retorna 200 sem corpo. Não consulta, valida transição ou grava status. O exemplo PENDING → PAID do Swagger diverge do enum real. |

As três rotas têm @PreAuthorize para ADMIN e CAIXA, @Operation e @ApiResponses. Os testes de segurança verificam acesso e status HTTP, usando mock do caso de uso de criação. Eles aceitam os retornos vazios de consulta e atualização. VendaController · Serviço de criação · Teste de segurança

- Venda. Faltam listagem filtrada e paginada, detalhe real, edição controlada enquanto pendente e conclusão/cancelamento com efeitos consistentes no estoque e no caixa. Venda.status já suporta PENDENTE, CONCLUIDA e CANCELADA. Cancelar por status preserva itens, pagamentos e dados fiscais. Campos ou eventos para registrar autor, data e motivo do cancelamento exigem persistência adicional. Itens e pagamentos são partes da venda, persistidas em cascata. A edição do agregado precisa preservar o histórico após a conclusão. Venda · StatusVenda
- Registro e idempotência. O serviço retorna 404 para item inexistente e 422 para pagamento insuficiente ou turno incompatível. O OpenAPI cita estoque insuficiente, embora esse fluxo não consulte saldo. O cliente informado segue para a FK sem validação de aplicação. A chave aceita qualquer String na rota, enquanto a coluna tem limite de 36 caracteres. A consulta prévia detecta reuso sequencial, mas o adaptador não traduz a colisão concorrente da restrição única para o 409 do contrato. Serviço de criação · Adaptador de idempotência · Migration de idempotência
- Operação de caixa. TerminalCaixa, TurnoCaixa e MovimentacaoCaixa existem no domínio e no banco. O repositório de turno é usado na criação de venda, mas não há API de cadastro de terminal, abertura e fechamento de turno ou sangria e suprimento. A venda depende de um turno provisionado fora da API. Terminal já possui ativo. Turno já possui estados de abertura e fechamento. Movimentações financeiras devem permanecer consultáveis para conferência e auditoria. Esquema de caixa e vendas · RepositorioTurnoCaixa

## Infraestrutura (infra)

| Rota do AuthController | Comportamento verificado |
|---|---|
| POST /api/v1/autenticacao/entrar | Pública por configuração. Valida o corpo, autentica e emite JWT com validade de duas horas. Credenciais inválidas ou conta inativa geram 401. |
| POST /api/v1/autenticacao/registrar | Valida o corpo, exige ADMIN na configuração e em @PreAuthorize, normaliza e-mail, gera hash BCrypt, grava conta ativa e retorna 201. Duplicidade retorna 409. A persistência é chamada diretamente no controller. |

- Utilizadores. AuthController é o único controller sob infra. Faltam listagem paginada, filtros, detalhe por ID, edição de e-mail/perfil, alteração de senha e inativação/reativação. User.ativo e a coluna utilizador.ativo já existem. O filtro JWT relê o utilizador e confere atividade e perfil a cada requisição, então uma conta inativa ou uma autoridade divergente é recusada enquanto essa condição persistir. Inativar preserva o operador referenciado em movimentações e turnos. A V4 removeu filial_id do utilizador. A autorização por empresa, filial ou turno precisa de uma regra explícita nas operações em que esse escopo for exigido. AuthController · User · SecurityFilter · V4
- Cadastros de referência. empresa, filial e pessoa já existem na V1, sem entidades Java ou controllers correspondentes. São dependências de catálogo, recebimento, terminais e vendas. Se a manutenção desses registros ocorrer pela API, faltam cadastro, listagem, detalhe, edição e inativação, que exigiria novas colunas. As tabelas dados_trabalhistas e dependente também existem na V1, sem fluxo Java identificado no escopo auditado. Esquema de referência
- Contrato transversal. @EnableMethodSecurity está ativo. O GlobalExceptionHandler cobre erros de domínio selecionados e validação de corpo. Os handlers do Spring Security retornam o mesmo ApiErrorResponse para 401/403. JSON malformado, enum ou UUID inválido e cabeçalho obrigatório ausente não têm mapeamento explícito no advice. O handler genérico de parâmetro ausente sempre menciona o XML da NF-e. Login e registro têm @Valid, mas carecem de @Operation e @ApiResponses, e não há suíte específica de autenticação ou utilizadores. SecurityConfig · GlobalExceptionHandler · SecurityErrorWriter

# Issues para o GitHub

Os códigos, filtros e critérios de acesso das novas operações são propostas para implementação. As rotas apresentadas no diagnóstico são as verificadas no código. A resolução da duplicidade Flyway antecede as mudanças de schema. Os cadastros de referência habilitam as validações por empresa e filial, e a operação de turnos habilita o fluxo completo de venda pela API.

———

## Épico: Estoque

### Issue: [Backend] Persistir o cadastro de produtos e o saldo inicial

Relacionado a: STK-001 / Módulo de Estoque
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
POST /api/v1/products devolve 201 sem gravar dados. O DTO atual não representa todos os dados exigidos por Item nem identifica a filial para lançamento de saldo inicial. A busca singular por EAN depende de uma regra de unicidade que a V3 não garante.

Critérios de Aceite:

- [ ] Cadastro atômico: Gravar produto com empresa, tipo, preço e categoria válida quando informada. Quando houver saldo inicial, validar filial, quantidade e controle de estoque, gravando saldo e movimento na mesma transação.
- [ ] Acesso e respostas: Permitir ADMIN e STOCKIST. Retornar 201 com identificador persistido, 400 por payload inválido, 404 por referência inexistente, 409 por EAN em conflito e 422 por regra de negócio, usando ApiErrorResponse para erros.
- [ ] OpenAPI e testes: Documentar campos, respostas e escopo da unicidade. Cobrir cadastro, saldo inicial, rollback, colisão de EAN e 401/403.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Adequar DTOs e definir a unicidade do EAN de acordo com o escopo da busca. Tratar duplicidades preexistentes antes de adicionar a restrição Flyway.
- [ ] Criar porta de cadastro e serviço transacional com acesso a catálogo, referências e movimentações.
- [ ] Conectar ProdutoController ao caso de uso com @Valid, @PreAuthorize, @Operation e @ApiResponses.
- [ ] Adicionar testes unitários de serviço e controller e validar a restrição no PostgreSQL. Executar mvn -B test.

———

## Épico: Estoque

### Issue: [Backend] Consultar, editar e inativar produtos

Relacionado a: STK-002 / Módulo de Estoque
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
O catálogo oferece apenas busca operacional por EAN. Item não possui estado de inativação e seu ID é referenciado por saldos, lotes, movimentos e vendas.

Critérios de Aceite:

- [ ] Ciclo do produto: Oferecer listagem paginada por nome, categoria e atividade, detalhe por UUID, edição de dados de catálogo e inativação lógica. Preservar referências históricas, impedir novos usos operacionais de inativos e manter tratamento explícito para saldo remanescente e estornos.
- [ ] Acesso e respostas: Permitir gestão a ADMIN e STOCKIST e manter a busca por EAN para CAIXA. Retornar 200 para leitura e edição, 204 para inativação idempotente, 404 para ID inexistente e 409/422 para conflitos ou regras de negócio, com erros padronizados.
- [ ] OpenAPI e testes: Documentar filtros, paginação e visibilidade de inativos. Cobrir edição, inativação repetida e rejeição de inativos em novas operações.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Adicionar estado de atividade a Item por Flyway com preenchimento dos registros existentes e criar DTOs de filtro, detalhe e edição.
- [ ] Expandir o caso de uso de consulta e implementar edição e inativação transacionais. Aplicar a política de atividade à busca por EAN e aos casos de uso de estoque e vendas.
- [ ] Adicionar rotas em ProdutoController com validação de filtros e @Valid nos corpos, RBAC e documentação de respostas.
- [ ] Adicionar testes unitários de serviço e controller. Executar mvn -B test.

———

## Épico: Estoque

### Issue: [Backend] Expor o cadastro e a manutenção de categorias

Relacionado a: STK-003 / Módulo de Estoque
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
Categoria é vinculada à empresa e referenciada por Item. Existe no domínio e na V1, sem caso de uso ou API de manutenção.

Critérios de Aceite:

- [ ] Ciclo da categoria: Criar, listar com paginação e filtros de nome e atividade, consultar por UUID, editar e inativar. Preservar vínculos existentes e impedir novas associações com categoria inativa ou de outra empresa.
- [ ] Acesso e respostas: Permitir gestão a ADMIN e STOCKIST dentro do escopo autorizado. Retornar 201/200/204 no sucesso e 400/404/409/422 conforme validação, ausência, conflito ou regra de negócio, com ApiErrorResponse.
- [ ] OpenAPI e testes: Documentar escopo por empresa e efeitos da inativação. Cobrir vínculos existentes e tentativas de associação inválida.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Criar DTOs e adicionar atividade à categoria por migration, preenchendo registros existentes.
- [ ] Criar portas de entrada e serviço transacional para manutenção por empresa com adaptador de persistência.
- [ ] Expor as operações REST com @Valid nos corpos, @PreAuthorize, @Operation e @ApiResponses.
- [ ] Adicionar testes unitários de serviço e controller. Executar mvn -B test.

———

## Épico: Estoque

### Issue: [Backend] Consultar e corrigir movimentações e garantir a consistência de saldos e lotes

Relacionado a: STK-004 / Módulo de Estoque
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
Entradas e baixas gravam movimentos, mas não há consulta do histórico nem fluxo de correção. A entrada associa ID de lote sem validar sua relação com o item ou movimentar seu saldo. A baixa não recebe lote e as gravações concorrentes podem sobrescrever o mesmo saldo.

Critérios de Aceite:

- [ ] Rastreabilidade e saldo: Listar e consultar por ID saldos, lotes e movimentos, com filtros pertinentes de filial, item, período e documento. Registrar correções como movimentos vinculados ao original. Validar referências e manter os saldos de item e lote coerentes sob concorrência, com proteção contra entrada duplicada.
- [ ] Acesso e respostas: Permitir operações a ADMIN e STOCKIST no escopo autorizado. Preservar 200 nas operações existentes e padronizar 400, 404, 409 para duplicidade/conflito e 422 para saldo ou lote incompatível.
- [ ] OpenAPI e testes: Documentar filtros, quantidades fracionárias quando permitidas e regras por lote. Cobrir rollback, simultaneidade, referência de lote incorreta e compensação repetida.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Criar DTOs de consulta e correção. Modelar o vínculo da compensação, a unicidade de saldo por filial/item e a identificação da confirmação de entrada, preservando documentos com várias linhas.
- [ ] Criar casos de uso de consulta e compensação. Ajustar os serviços de entrada e baixa para validar filial, fornecedor e lote, aplicar concorrência segura e registrar criação ou atualização de lote no fluxo de estoque.
- [ ] Expor consultas e correção com filtros validados, @Valid nos corpos, RBAC e @ApiResponses. Atualizar os contratos de entrada e baixa.
- [ ] Adicionar testes de serviço e controller e integração PostgreSQL para integridade e concorrência. Executar mvn -B test.

———

## Épico: Vendas

### Issue: [Backend] Implementar detalhe e listagem paginada de vendas

Relacionado a: SLS-001 / Módulo de Vendas
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
GET /api/v1/sales/{id} retorna 200 sem corpo. O repositório existente oferece persistência básica e não há caso de uso para buscar ou listar vendas.

Critérios de Aceite:

- [ ] Consultas: Retornar detalhe por UUID com status, totais, itens e pagamentos. Listar resumos em páginas com ordenação estável e filtros de status, período e turno, incluindo vendas canceladas conforme os filtros.
- [ ] Acesso e respostas: Permitir ADMIN e CAIXA com escopo de consulta definido por perfil. Retornar 200 com resposta tipada, 400 por filtro ou UUID inválido e 404 para detalhe inexistente ou fora do escopo, com ApiErrorResponse.
- [ ] OpenAPI e testes: Documentar campos, ordenação, filtros e escopo. Cobrir páginas vazias, detalhe completo e isolamento entre operadores.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Reutilizar RespostaVendaDTO onde couber e criar DTOs de resumo, detalhe e filtros para os dados adicionais.
- [ ] Criar porta de consulta e serviço de leitura transacional, com consulta paginada de resumos e carregamento de itens e pagamentos no detalhe.
- [ ] Implementar o GET existente e a listagem no VendaController com validação de parâmetros, @PreAuthorize e @ApiResponses.
- [ ] Adicionar testes unitários de serviço e controller. Executar mvn -B test.

———

## Épico: Vendas

### Issue: [Backend] Validar o registro de vendas e garantir idempotência sob concorrência

Relacionado a: SLS-002 / Módulo de Vendas
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
ServicoCriarVendaImpl grava venda pendente, itens, pagamentos e chave em transação. A checagem prévia da chave não trata colisões concorrentes, o cabeçalho não é validado contra o limite da coluna e o cliente informado segue diretamente para a FK.

Critérios de Aceite:

- [ ] Registro consistente: Validar chave, referências, preços, quantidades, pagamentos e turno. Duas requisições concorrentes com a mesma chave resultam em uma única venda. O consumidor final sem cliente identificado continua válido.
- [ ] Acesso e respostas: Manter ADMIN e CAIXA, 201 para criação e 409 para reuso sequencial ou concorrente. Usar 400 para cabeçalho ou corpo inválido, 404 para referências ausentes e 422 para regra de negócio, com ApiErrorResponse.
- [ ] OpenAPI e testes: Documentar o limite da chave, o estado PENDENTE e a etapa em que o estoque é afetado. Cobrir concorrência, rollback e os erros do contrato.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Ajustar validações do cabeçalho e dos DTOs, incluindo elementos nulos das coleções e precisão compatível com a persistência.
- [ ] Ajustar CasoDeUsoCriarVenda, ServicoCriarVendaImpl e PortaIdempotencia para validar referências e traduzir colisões da chave preservando a atomicidade da venda.
- [ ] Revisar @Valid, @PreAuthorize, @Operation e @ApiResponses do POST existente.
- [ ] Adicionar testes de serviço e controller e teste concorrente em PostgreSQL. Executar mvn -B test.

———

## Épico: Vendas

### Issue: [Backend] Editar vendas pendentes e implementar conclusão e cancelamento

Relacionado a: SLS-003 / Módulo de Vendas
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
PATCH /api/v1/sales/{id}/status valida o corpo e devolve 200 sem gravar. O domínio já representa venda pendente, concluída e cancelada. A conclusão e o cancelamento precisam preservar o histórico e manter estoque, pagamentos e caixa coerentes.

Critérios de Aceite:

- [ ] Transições auditáveis: Permitir edição de venda pendente com recálculo dos totais. Concluir uma única vez, aplicando os efeitos de estoque e caixa definidos para a venda. Cancelar com autor, data e motivo, usando compensações apenas para efeitos já aplicados e preservando itens, pagamentos e dados fiscais.
- [ ] Acesso e respostas: Definir permissões de ADMIN e CAIXA por ação e turno. Retornar 200 com o estado persistido, 404 para venda ausente, 409 para transição incompatível e 422 para impedimento de negócio, com erros padronizados.
- [ ] OpenAPI e testes: Documentar a matriz de transições com os valores reais do enum. Cobrir edição após conclusão, estoque insuficiente, concorrência, repetição e cancelamento com e sem efeitos anteriores.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Adequar DTOs de edição e transição. Persistir auditoria de cancelamento por migration e usar controle de concorrência para o agregado.
- [ ] Criar portas de edição e transição com serviços transacionais integrados às operações de estoque e caixa. Tratar separadamente pagamentos registrados e efeitos financeiros confirmados.
- [ ] Conectar o PATCH existente ao caso de uso e expor a edição com @Valid, @PreAuthorize e @ApiResponses.
- [ ] Adicionar testes unitários de serviço e controller e verificar a atomicidade das compensações. Executar mvn -B test.

———

## Épico: Vendas

### Issue: [Backend] Implementar o ciclo de terminais, turnos e movimentações de caixa

Relacionado a: SLS-004 / Módulo de Vendas
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
TerminalCaixa, TurnoCaixa e MovimentacaoCaixa estão modelados. A venda depende de um turno aberto, mas a API auditada não oferece operações para provisionar o terminal ou operar o turno.

Critérios de Aceite:

- [ ] Operação de caixa: Cadastrar, listar, consultar, editar e inativar terminais. Abrir, listar, consultar e fechar turnos com os saldos calculado e declarado. Registrar e consultar sangrias e suprimentos. Preservar turnos encerrados e movimentos para conferência, com correções auditáveis.
- [ ] Acesso e respostas: Reservar manutenção de terminais a ADMIN e limitar ações de CAIXA ao turno autorizado. Retornar 201/200/204 no sucesso e erros padronizados para recurso ausente, turno duplicado, terminal inativo ou operação em turno encerrado.
- [ ] OpenAPI e testes: Documentar papéis, filtros, saldo de fechamento e estados ABERTO, FECHADO e COM_QUEBRA. Cobrir fluxo completo, concorrência na abertura e preservação do histórico.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Criar DTOs administrativos e operacionais. Reutilizar TerminalCaixa.active e StatusTurno. Adicionar restrições de abertura concorrente por migration conforme as regras de operador e terminal.
- [ ] Criar portas e serviços transacionais de terminal, turno e movimentação, reaproveitando RepositorioTurnoCaixa e os tipos de movimentação existentes.
- [ ] Expor operações REST com paginação nas listagens, @Valid nos corpos, @PreAuthorize, @Operation e @ApiResponses.
- [ ] Adicionar testes de serviço e controller e integração de abertura e fechamento. Executar mvn -B test.

———

## Épico: Infraestrutura

### Issue: [Backend] Completar o ciclo de vida de utilizadores

Relacionado a: INF-001 / Módulo de Infraestrutura
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
Login e registro estão implementados. O registro grava diretamente pelo repositório no AuthController. User.ativo já existe e é consultado pela autenticação. Faltam operações de administração de contas.

Critérios de Aceite:

- [ ] Gestão de contas: Listar com paginação e filtros de e-mail, perfil e atividade, consultar por ID, editar e-mail e perfil, redefinir senha e inativar ou reativar. Manter e-mail único sem distinção de caixa e preservar referências históricas. Omitir credenciais e hashes das respostas.
- [ ] Acesso e respostas: Restringir operações administrativas a ADMIN. Retornar 200/204 no sucesso, 400 por dados inválidos, 404 por ausência e 409 por conflito, com ApiErrorResponse. Login e JWT devem recusar a conta enquanto estiver inativa.
- [ ] OpenAPI e testes: Documentar login, registro e manutenção. Cobrir permissões, e-mail duplicado, credenciais inválidas, inativação e mudança de perfil com JWT emitido anteriormente.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Criar DTOs de gestão e regras de tamanho compatíveis com o schema. Reutilizar ativo, o índice da V5 e BCrypt.
- [ ] Extrair o cadastro para uma porta de entrada e um serviço transacional. Implementar os casos de uso de consulta e manutenção.
- [ ] Manter os contratos de login e registro e expor a gestão com @Valid, @PreAuthorize nas rotas administrativas e @ApiResponses.
- [ ] Adicionar testes unitários de serviço e controller e testes de autenticação. Executar mvn -B test.

———

## Épico: Infraestrutura

### Issue: [Backend] Disponibilizar cadastros de empresa, filial e pessoa

Relacionado a: INF-002 / Módulo de Infraestrutura
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
As três tabelas já sustentam FKs dos fluxos auditados. Esses fluxos recebem UUIDs de referência e não contam com casos de uso para consultar ou validar esses dados no domínio da aplicação.

Critérios de Aceite:

- [ ] Cadastros de referência: Criar, listar com filtros e paginação, consultar por ID, editar e inativar empresas, filiais e pessoas. Preservar os vínculos históricos e distinguir os papéis de cliente e fornecedor nas novas operações.
- [ ] Acesso e respostas: Restringir manutenção a ADMIN e aplicar o escopo de empresa às consultas autorizadas. Retornar 201/200/204 no sucesso e 400/404/409/422 para falhas correspondentes, com ApiErrorResponse.
- [ ] OpenAPI e testes: Documentar vínculos, filtros e inativação. Cobrir referência inexistente, vínculo com outra empresa e uso de cadastro inativo.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Mapear as tabelas da V1 em entidades e DTOs. Adicionar atividade por migration com preenchimento para registros existentes.
- [ ] Criar portas e serviços transacionais de manutenção e consulta. Disponibilizar validações de referência para estoque e vendas.
- [ ] Expor operações REST com validação de parâmetros e @Valid nos corpos, @PreAuthorize, @Operation e @ApiResponses.
- [ ] Adicionar testes unitários de serviço e controller. Executar mvn -B test.

———

## Épico: Infraestrutura

### Issue: [Backend] Padronizar erros de validação, negócio e segurança na API

Relacionado a: INF-003 / Infraestrutura transversal
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
GlobalExceptionHandler e os handlers de segurança já produzem ApiErrorResponse. Algumas falhas de entrada seguem o tratamento padrão do Spring e parâmetro ausente recebe uma mensagem específica de NF-e, mesmo fora da rota de upload.

Critérios de Aceite:

- [ ] Validação HTTP: Retornar 400 padronizado para JSON malformado, UUID ou enum inválido, cabeçalho, parâmetro ou arquivo obrigatório ausente e restrições de DTO. A resposta identifica o dado inválido ou ausente sem expor detalhes internos.
- [ ] Domínio e segurança: Manter 401/403 pelos handlers de autenticação e acesso e mapear 404/409/422 no advice conforme a falha. Tratar exceções de negócio de forma explícita para preservar a identificação de falhas internas.
- [ ] OpenAPI e testes: Alinhar os códigos e o schema de erro das rotas auditadas. Cobrir conversão de parâmetros, corpos inválidos e regressões de RBAC.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Revisar ApiErrorResponse e as restrições dos DTOs para manter um contrato de erro comum.
- [ ] Ajustar os serviços por meio das portas existentes para lançar falhas de negócio específicas, incluindo documento de compra duplicado.
- [ ] Complementar GlobalExceptionHandler e revisar @Valid, @PreAuthorize, @Operation e @ApiResponses nas rotas auditadas.
- [ ] Adicionar testes do advice e dos controllers para erros de entrada, domínio e segurança. Executar mvn -B test.

———

## Épico: Infraestrutura

### Issue: [Backend] Resolver a colisão de migrations V7 e validar o schema no PostgreSQL

Relacionado a: INF-004 / Infraestrutura de persistência
Perfil: Desenvolvedor Backend (Java / Spring Boot)

Contexto:
A árvore local contém duas migrations V7, das quais apenas a de idempotência é rastreada. A configuração principal habilita Flyway e valida o schema com Hibernate. O perfil H2 desabilita Flyway e gera tabelas diretamente das entidades.

Critérios de Aceite:

- [ ] Histórico de migrations: Conferir quais versões já foram aplicadas e resolver a duplicidade com uma sequência única que preserve o histórico dos ambientes existentes. Dar destino explícito à carga local de cadastros.
- [ ] Validação do backend: Inicializar com Flyway e validação JPA em PostgreSQL limpo e atualizar a partir da versão anterior suportada. Confirmar os vínculos e a restrição de idempotência usados pelos serviços.
- [ ] Cobertura automatizada: Adicionar verificação de migrations em PostgreSQL e manter a suíte de mvn -B test executável.

Tarefas Técnicas (Spring Boot / Arquitetura Hexagonal):

- [ ] Conferir a versão e o checksum registrados e atribuir versão inédita à carga se ela fizer parte do histórico. Se for dado de desenvolvimento, configurá-la como carga desse ambiente.
- [ ] Exercitar os serviços pelas portas de entrada existentes em um banco migrado, incluindo persistência da chave e de seus dados de venda na mesma transação.
- [ ] Verificar os contratos das rotas dependentes da persistência, incluindo os códigos já documentados em @ApiResponses e a aplicação do RBAC.
- [ ] Adicionar testes de migração e integração PostgreSQL e executar mvn -B test.

———