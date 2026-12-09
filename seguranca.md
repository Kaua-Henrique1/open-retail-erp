# Segurança e autorização

Este documento descreve os níveis de acesso implementados pela API do Retail ERP.

## Papéis disponíveis

O sistema usa os seguintes valores no enum `Perfil`:

| Papel do sistema | Autoridade Spring | Uso |
|---|---|---|
| `ADMIN` | `ROLE_ADMIN` | Administração e cadastro de usuários |
| `STOCKIST` | `ROLE_STOCKIST` | Operações de entrada de estoque |
| `CAIXA` | `ROLE_CAIXA` | Operações relacionadas ao caixa |

Não existem atualmente os papéis `STOCK` ou `SALES` no código. Para documentação por módulo, use a correspondência abaixo:

- **STOCK**: papel funcional relacionado a estoque, implementado como `STOCKIST`.
- **SALES**: papel funcional relacionado a vendas, implementado atualmente como `CAIXA`.

O JWT contém a autoridade no claim `role`.

## Regras gerais

- Swagger e arquivos OpenAPI são públicos.
- `POST /api/v1/autenticacao/entrar` é público.
- `POST /api/v1/autenticacao/registrar` exige `ADMIN`.
- Qualquer outra rota exige um usuário autenticado.
- Sem `PreAuthorize` específico, todos os papéis autenticados podem acessar a rota.
- Uma requisição sem token válido retorna `401`. Com token válido, mas sem autoridade necessária, retorna `403`.

## Autorização por endpoint
> OBS: O Endpoint dos REPORTS serão refatoradas para restringir o acesso a usuários com papel `ADMIN`. Atualmente, qualquer usuário autenticado pode acessar os relatórios.

| Método | Endpoint | Restrição de autorização |
|---|---|---|
| `POST` | `/api/v1/autenticacao/entrar` | Público |
| `POST` | `/api/v1/autenticacao/registrar` | `ADMIN` |
| `POST` | `/api/v1/stock/inbound/xml-preview` | `ADMIN` ou `STOCKIST` |
| `POST` | `/api/v1/stock/inbound/confirm` | `ADMIN` ou `STOCKIST` |
| `POST` | `/api/v1/products` | Qualquer usuário autenticado; ainda não há restrição por papel |
| `GET` | `/api/v1/products/ean/{barcode}` | `ADMIN`, `STOCKIST` ou `CAIXA` |
| `POST` | `/api/v1/sales` | `ADMIN` ou `CAIXA` |
| `GET` | `/api/v1/sales/{id}` | `ADMIN` ou `CAIXA` |
| `PATCH` | `/api/v1/sales/{id}/status` | `ADMIN` ou `CAIXA` |
| `GET` | `/api/v1/reports/inventory` | Qualquer usuário autenticado; ainda não há restrição por papel |
| `GET` | `/api/v1/reports/sales-summary` | Qualquer usuário autenticado; ainda não há restrição por papel |
| `GET` | `/api/v1/reports/slow-moving-products` | Qualquer usuário autenticado; ainda não há restrição por papel |

As rotas de documentação abaixo são públicas:

- `/v3/api-docs/**`
- `/api-docs/**`
- `/swagger-ui/**`
- `/swagger-ui.html`
- `/swagger-resources/**`
- `/webjars/**`

## Restrições por módulo

### STOCK

O módulo de estoque possui restrição explícita apenas em `/api/v1/stock/inbound/**`. Esses endpoints aceitam `ADMIN` e `STOCKIST`.

O cadastro de produtos (`POST /api/v1/products`) é acessível a qualquer usuário autenticado. A consulta por código de barras (`GET /api/v1/products/ean/{barcode}`) aceita `ADMIN`, `STOCKIST` e `CAIXA`.

### SALES

Os endpoints de venda aceitam os papéis `ADMIN` e `CAIXA`. Usuários com outros papéis autenticados, como `STOCKIST`, recebem `403`.

Para criar uma venda (`POST /api/v1/sales`), além da autorização, o usuário autenticado deve possuir exatamente um turno de caixa com status `ABERTO`. A venda é associada a esse turno. Se não houver turno aberto, ou se houver mais de um, a operação é rejeitada com `422 Unprocessable Entity`.

### Relatórios

Os relatórios não possuem restrição explícita por papel. Qualquer usuário autenticado pode consultar os três endpoints de relatório.
