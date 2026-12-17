# Retail ERP — Backend

## Login do administrador (desenvolvimento)

- **E-mail:** `admin@megaerp.com`
- **Senha:** `MegaErpDev@123`

Essas credenciais são definidas nos dados iniciais de desenvolvimento em
`src/main/resources/db/seed/V2__popular_dados_iniciais.sql`. A carga desses dados
é habilitada pelo perfil `dev`. Para iniciar com esse perfil:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Faça login com `POST /api/v1/autenticacao/entrar`:

```json
{
  "email": "admin@megaerp.com",
  "password": "MegaErpDev@123"
}
```

As credenciais acima correspondem à conta criada pela carga inicial; caso a
senha tenha sido alterada no banco, utilize a senha atual.
