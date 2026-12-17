# Parâmetros para testar os controllers pelo Swagger

Este guia cobre as 12 rotas dos 5 controllers atuais. Os exemplos usam os dados de `src/main/resources/db/seed/V2__popular_dados_iniciais.sql`. Os corpos e as regras foram conferidos nos controllers, DTOs e serviços; as chamadas não foram executadas contra o banco.

## 1. Preparar o Swagger e a autenticação

Com o PostgreSQL configurado, inicie o backend com a carga de desenvolvimento:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

- URL padrão do backend: `http://localhost:8080` (ajuste se configurar `PORT`).
- Swagger: `http://localhost:8080/swagger-ui/index.html`.
- Documento OpenAPI: `http://localhost:8080/v3/api-docs`.
- Nas rotas, clique em **Try it out**, preencha os parâmetros e clique em **Execute**.
- Para corpos JSON, use `Content-Type: application/json`, selecionado pelo Swagger.
- Faça login, copie o campo `accessToken` da resposta e clique em **Authorize** → `bearerAuth`. Cole somente o token, sem o prefixo `Bearer`.
- O Swagger enviará `Authorization: Bearer <token>` nas rotas protegidas. Ao trocar de perfil, substitua o token em **Authorize**.
- Os IDs do usuário e do operador são obtidos do token; não precisam ser enviados no corpo.

### Contas da carga inicial

| Perfil | E-mail | Senha | Uso |
| --- | --- | --- | --- |
| ADMIN | `admin@megaerp.com` | `MegaErpDev@123` | Cadastro de usuários, produtos e estoque |
| STOCKIST | `estoquista@megaerp.com` | `MegaErpDev@123` | Produtos e movimentações de estoque |
| CAIXA | `caixa@megaerp.com` | `MegaErpDev@123` | Consulta de produtos e vendas; possui turno aberto na Matriz |

O ADMIN tem permissão para vendas, mas a carga inicial só abre turno para o CAIXA. Use o token do CAIXA para criar a venda. Se as contas ou senhas já foram modificadas, use os dados atuais do banco.

### IDs existentes para os exemplos

| Referência | Valor |
| --- | --- |
| Empresa | `00000000-0000-4000-8000-000000000001` |
| Filial Matriz | `00000000-0000-4000-8000-000000000101` |
| Filial 2 | `00000000-0000-4000-8000-000000000102` |
| Fornecedor Distribuidora Avenida | `00000000-0000-4000-8000-000000000201` |
| Cliente Ana Ribeiro | `00000000-0000-4000-8000-000000000203` |
| Categoria Limpeza e Lavanderia | `00000000-0000-4000-8000-000000000402` |
| Produto Prendedor de roupa plástico 12 un | `00000000-0000-4000-8000-000000010001` |
| EAN do prendedor | `7891000000014` |
| Produto Pote hermético quadrado 500 ml | `00000000-0000-4000-8000-000000010004` |

O prendedor inicia com saldo 75 na Matriz e preço 6.90. O pote inicia com saldo 2. Os testes que movimentam estoque alteram esses saldos.

## 2. AuthController

### POST /api/v1/autenticacao/entrar

**Autenticação:** pública. **Resposta de sucesso:** `200`, com `accessToken`, `tokenType`, `expiresIn`, `userId` e `role`.

| Campo do corpo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| email | string | Sim | E-mail válido e não vazio |
| password | string | Sim | Não vazio |

```json
{
  "email": "admin@megaerp.com",
  "password": "MegaErpDev@123"
}
```

Para testar estoque ou vendas, substitua `email` por `estoquista@megaerp.com` ou `caixa@megaerp.com`, respectivamente. A senha inicial é a mesma.

### POST /api/v1/autenticacao/registrar

**Perfil:** ADMIN. **Resposta de sucesso:** `201`.

| Campo do corpo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| email | string | Sim | E-mail válido e ainda não cadastrado |
| password | string | Sim | Não vazio |
| role | enum | Sim | `ADMIN`, `STOCKIST`, `CAIXA` |

```json
{
  "email": "estoquista.extra@megaerp.com",
  "password": "Senha@123",
  "role": "STOCKIST"
}
```

Repetir o cadastro com o mesmo e-mail retorna `409`. Um novo usuário CAIXA não recebe automaticamente o turno aberto do caixa da carga inicial.

## 3. ProdutoController

### POST /api/v1/products

**Perfis:** ADMIN ou STOCKIST. **Resposta de sucesso:** `201`; guarde o `id` retornado para consultar o novo produto.

| Campo do corpo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| companyId | UUID | Sim | Empresa existente |
| type | enum | Sim | `PRODUTO` ou `SERVICO` |
| name | string | Sim | Não vazio; máximo 150 caracteres |
| barcode | string | Não | Exatamente 8 ou 13 dígitos; único no catálogo; omita ou use null se não houver |
| price | decimal | Sim | Maior que zero; até 11 dígitos inteiros e 4 casas decimais |
| quantity | decimal | Não | Saldo inicial >= 0; até 11 dígitos inteiros e 4 casas; omissão ou zero cadastra somente o item |
| minQuantity | decimal | Não | >= 0; até 7 dígitos inteiros e 3 casas; padrão zero |
| categoryId | UUID | Não | Categoria existente da mesma empresa |
| branchId | UUID | Condicional | Filial existente da mesma empresa; exigida para quantity > 0 |
| stockControlled | boolean | Não | Padrão true para PRODUTO e false para SERVICO; deve ser true para saldo inicial positivo |

Exemplo com todos os campos, sem EAN:

```json
{
  "companyId": "00000000-0000-4000-8000-000000000001",
  "type": "PRODUTO",
  "name": "Pano de microfibra 30 x 30 cm",
  "barcode": null,
  "price": 5.90,
  "quantity": 50,
  "minQuantity": 5,
  "categoryId": "00000000-0000-4000-8000-000000000402",
  "branchId": "00000000-0000-4000-8000-000000000101",
  "stockControlled": true
}
```

Para testar EAN, substitua null por `"7891234567895"`, desde que ainda não exista no banco. Reutilizar um EAN cadastrado retorna `409`.

Exemplo mínimo de serviço, sem saldo inicial:

```json
{
  "companyId": "00000000-0000-4000-8000-000000000001",
  "type": "SERVICO",
  "name": "Serviço de montagem",
  "price": 30.00
}
```

### GET /api/v1/products

**Perfis:** ADMIN, STOCKIST ou CAIXA. **Resposta de sucesso:** `200`, catálogo paginado. **Corpo:** nenhum.

Todos os parâmetros de consulta são opcionais:

| Parâmetro query | Tipo | Exemplo | Regra/padrão |
| --- | --- | --- | --- |
| nome | string | `Prendedor` | Trecho do nome, sem diferenciar maiúsculas/minúsculas |
| ean | string | `7891000000014` | Correspondência exata |
| categoriaId | UUID | `00000000-0000-4000-8000-000000000402` | Filtra categoria |
| tipo | enum | `PRODUTO` | `PRODUTO` ou `SERVICO` |
| filialId | UUID | `00000000-0000-4000-8000-000000000101` | Saldo da filial; omitido consolida saldos |
| apenasComEstoque | boolean | `true` | true exige saldo positivo no recorte; false ou omitido não restringe |
| page | integer | `0` | Página começa em zero; padrão 0 |
| size | integer | `20` | Tamanho positivo; padrão 20 |
| sort | string/array de strings | `nome,asc` | Padrão nome crescente; formato campo,asc ou campo,desc |

Campos aceitos em `sort`: `id`, `nome`, `codigoBarras`, `sku`, `marca`, `tipo`, `precoVendaPadrao`, `categoriaId`. Para múltiplas ordenações, envie mais de um valor de `sort` (ex.: `sort=nome,asc&sort=id,desc`). Se o Swagger mostrar um array, adicione um valor por item.

Exemplo completo com filtros compatíveis entre si:

```text
/api/v1/products?nome=Prendedor&ean=7891000000014&categoriaId=00000000-0000-4000-8000-000000000402&tipo=PRODUTO&filialId=00000000-0000-4000-8000-000000000101&apenasComEstoque=true&page=0&size=20&sort=nome,asc
```

Para listar todo o catálogo, deixe os filtros vazios. Não envie o texto `null` nos campos opcionais de query.

### GET /api/v1/products/{id}

**Perfis:** ADMIN, STOCKIST ou CAIXA. **Resposta de sucesso:** `200`. **Corpo:** nenhum.

| Parâmetro | Local | Tipo | Obrigatório | Exemplo |
| --- | --- | --- | --- | --- |
| id | path | UUID | Sim | `00000000-0000-4000-8000-000000010001` |
| filialId | query | UUID | Não | `00000000-0000-4000-8000-000000000101` |

Sem `filialId`, retorna saldo consolidado. Também é possível usar o ID retornado pelo cadastro de produto.

### GET /api/v1/products/ean/{barcode}

**Perfis:** ADMIN, STOCKIST ou CAIXA. **Resposta de sucesso:** `200`. **Corpo:** nenhum.

| Parâmetro | Local | Tipo | Obrigatório | Exemplo |
| --- | --- | --- | --- | --- |
| barcode | path | string | Sim | `7891000000014` |

Não há parâmetros de consulta. EAN não encontrado retorna `404`.

## 4. EntradaEstoqueController

### POST /api/v1/stock/inbound/xml-preview

**Perfis:** ADMIN ou STOCKIST. **Resposta de sucesso:** `200`. **Content-Type:** `multipart/form-data`.

| Parâmetro | Local | Tipo | Obrigatório | Valor |
| --- | --- | --- | --- | --- |
| file | multipart/form-data | arquivo | Sim | XML de NF-e não vazio |

Salve o conteúdo abaixo em um arquivo `nota-demo.xml`. No Swagger, clique em **Choose File/Selecionar arquivo** no campo `file` e selecione esse arquivo. O Swagger monta o multipart automaticamente.

```xml
<nfeProc>
  <NFe>
    <infNFe Id="NFe23261200000000000272550010000000011000000010">
      <emit>
        <CNPJ>00000000000272</CNPJ>
        <xNome>Distribuidora Avenida Ltda.</xNome>
      </emit>
      <det>
        <prod>
          <cEAN>7891000000014</cEAN>
          <xProd>Prendedor de roupa plástico 12 un</xProd>
          <qCom>10.000</qCom>
          <vUnCom>4.28</vUnCom>
        </prod>
      </det>
    </infNFe>
  </NFe>
</nfeProc>
```

Este XML é um exemplo para o parser do projeto. A prévia não movimenta estoque. Com o produto da carga inicial, a correspondência deve ser `MATCHED` e `readyForConfirmation` deve ser true. Um EAN desconhecido produz `NOT_FOUND`; EAN vazio ou `SEM GTIN` produz `BARCODE_MISSING`.

### POST /api/v1/stock/inbound/confirm

**Perfis:** ADMIN ou STOCKIST. **Resposta de sucesso:** `200`. A execução aumenta o estoque e registra as movimentações.

| Campo do corpo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| branchId | UUID | Sim | Filial de destino |
| supplierId | UUID | Não | Pessoa/fornecedor; utilize o ID existente da carga inicial ou null |
| originDocument | string | Sim | Não vazio; documento ainda não utilizado em uma entrada de compra |
| items | array | Sim | Pelo menos um item |
| items[].itemId | UUID | Sim | Item existente que controla estoque |
| items[].quantityConfirmed | decimal | Sim | Maior que zero |
| items[].unitValue | decimal | Sim | Custo unitário maior que zero |
| items[].apportionedTaxes | decimal | Não | >= 0; omissão equivale a zero |
| items[].batchId | UUID | Condicional | Exigido quando o item controla lote; os produtos da carga inicial não controlam lote |

```json
{
  "branchId": "00000000-0000-4000-8000-000000000101",
  "supplierId": "00000000-0000-4000-8000-000000000201",
  "originDocument": "ENTRADA-SWAGGER-001",
  "items": [
    {
      "itemId": "00000000-0000-4000-8000-000000010001",
      "quantityConfirmed": 10.000,
      "unitValue": 4.28,
      "apportionedTaxes": 0,
      "batchId": null
    }
  ]
}
```

Use `ENTRADA-SWAGGER-002`, `ENTRADA-SWAGGER-003` etc. para novas entradas. Não copie `{{$uuid}}` do cliente HTTP para o Swagger: o Swagger não substitui essa expressão. A confirmação pode ser testada diretamente, sem executar a prévia antes.

## 5. BaixaEstoqueController

### POST /api/v1/stock/write-off

**Perfis:** ADMIN ou STOCKIST. **Resposta de sucesso:** `200`. A execução reduz o estoque e registra auditoria.

| Campo do corpo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| productId | UUID | Sim | Produto existente |
| quantity | integer | Sim | Inteiro maior que zero |
| reason | enum | Sim | `AVARIADO`, `VENCIDO`, `PERDA`, `FURTO` |
| branchId | UUID | Condicional | Pode ser omitido quando há somente um saldo aplicável; informe a Matriz nos exemplos |

```json
{
  "productId": "00000000-0000-4000-8000-000000010001",
  "quantity": 1,
  "reason": "AVARIADO",
  "branchId": "00000000-0000-4000-8000-000000000101"
}
```

Para testar saldo insuficiente (`422`), use `productId` igual a `00000000-0000-4000-8000-000000010004`, `quantity` igual a 3 e `reason` igual a `PERDA`, desde que o pote continue com seu saldo inicial de 2.

## 6. VendaController

### POST /api/v1/sales

**Perfis:** ADMIN ou CAIXA. **Use o token de caixa@megaerp.com**, que possui turno aberto na carga inicial. **Resposta de sucesso:** `201`; guarde o campo `id` retornado.

| Parâmetro | Local | Tipo | Obrigatório | Exemplo/regra |
| --- | --- | --- | --- | --- |
| Idempotency-Key | header | string | Sim | `550e8400-e29b-41d4-a716-446655440000`; use uma chave nova para cada nova venda |

| Campo do corpo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| customerId | UUID | Não | Cliente; omita ou use null para venda sem cliente |
| items | array | Sim | Pelo menos um item |
| items[].productId | UUID | Sim | Item existente |
| items[].quantity | decimal | Sim | Maior que zero |
| payments | array | Sim | Pelo menos um pagamento |
| payments[].method | enum | Sim | `DINHEIRO`, `PIX`, `CREDITO`, `DEBITO` |
| payments[].amount | decimal | Sim | Maior que zero |

```json
{
  "customerId": "00000000-0000-4000-8000-000000000203",
  "items": [
    {
      "productId": "00000000-0000-4000-8000-000000010001",
      "quantity": 2
    }
  ],
  "payments": [
    {
      "method": "PIX",
      "amount": 13.80
    }
  ]
}
```

O preço é obtido do cadastro do item; não há campo de preço na requisição. A soma dos pagamentos deve ser maior ou igual ao total dos itens. O exemplo usa 2 × 6.90 = 13.80. Ajuste o pagamento se o preço no banco tiver mudado.

Uma chave já utilizada retorna `409`, mesmo com o mesmo corpo. Ausência de turno aberto para o usuário autenticado ou pagamento insuficiente viola regra de negócio (`422`). O serviço atual registra a venda como `PENDENTE` e não executa baixa de estoque.

### GET /api/v1/sales/{id}

**Perfis:** ADMIN ou CAIXA. **Corpo:** nenhum.

| Parâmetro | Local | Tipo | Obrigatório | Valor |
| --- | --- | --- | --- | --- |
| id | path | UUID | Sim | Cole o campo id retornado ao criar a venda |

**Limitação atual:** o controller retorna `200` sem corpo, sem consultar a venda no banco. Esse retorno não comprova que o ID existe.

### PATCH /api/v1/sales/{id}/status

**Perfis:** ADMIN ou CAIXA.

| Parâmetro | Local | Tipo | Obrigatório | Valor |
| --- | --- | --- | --- | --- |
| id | path | UUID | Sim | Cole o campo id retornado ao criar a venda |
| status | corpo JSON | enum | Sim | `PENDENTE`, `CONCLUIDA`, `CANCELADA` |

```json
{
  "status": "CONCLUIDA"
}
```

**Limitação atual:** o corpo é validado, mas o controller retorna `200` sem corpo e não persiste o status nem consulta o ID no banco. Use os valores em português acima; `PENDING` e `PAID`, citados na descrição do Swagger, não pertencem ao enum atual.

## 7. Sequência sugerida e testes de erro

1. Faça login como ADMIN e autorize o Swagger.
2. Cadastre um usuário de exemplo.
3. Cadastre um produto e teste as três consultas de produtos.
4. Envie o XML de prévia, confirme uma entrada e faça uma baixa.
5. Faça login como CAIXA e substitua o token em Authorize.
6. Crie uma venda com uma nova Idempotency-Key e copie o id retornado.
7. Use esse id nas rotas GET de venda e PATCH de status, observando as limitações atuais.

| Teste | Como executar | Resultado esperado |
| --- | --- | --- |
| Campo obrigatório ausente | Login com password vazio ou cadastro com price nulo | 400 |
| Enum inválido | Baixa com reason `OUTRO` ou status `PAID` | 400 |
| UUID inválido | Consulta de produto com id `abc` | 400 |
| Sem autenticação | Remover autorização e chamar uma rota protegida | 401 |
| Perfil sem permissão | Usar token CAIXA para cadastrar produto | 403 |
| Produto inexistente | Consultar produto por UUID válido ausente no banco | 404 |
| E-mail duplicado | Repetir cadastro do mesmo usuário | 409 |
| EAN duplicado | Cadastrar produto com barcode `7891000000014` | 409 |
| Chave de venda repetida | Repetir Idempotency-Key de uma venda registrada | 409 |
| Saldo insuficiente | Baixar quantidade maior que o saldo atual | 422 |
| Pagamento insuficiente | Criar a venda de exemplo com amount 1.00 e chave nova | 422 |

Use ponto como separador decimal nos JSONs. Os valores entre crases nas tabelas são exemplos literais; não inclua as crases nos campos do Swagger. Não há rotas PUT ou DELETE nos controllers atuais.
