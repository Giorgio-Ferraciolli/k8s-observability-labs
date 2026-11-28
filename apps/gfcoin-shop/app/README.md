# GFCoin Shop

E-commerce simulado em **Spring Boot 3 (Java 21)**. Os usuários se cadastram, anunciam produtos com foto e compram uns dos outros usando **GFCoin**, uma moeda fictícia.

- Todo usuário novo começa com **1000 GFCoin**.
- Numa compra, o preço é **debitado do comprador** e **creditado ao vendedor**. Tudo acontece numa única transação de banco, com lock pessimista para evitar gasto duplo.
- As fotos ficam no **sistema de arquivos** (`/uploads`, um volume Docker) e são servidas em `/uploads/{arquivo}`.

## Como executar (Docker)

Pré-requisitos: Docker e Docker Compose.

```bash
docker-compose up --build
# ou: docker compose up --build
```

Acesse **http://localhost:8080**.

O primeiro build baixa as dependências do Maven e leva alguns minutos. A aplicação só sobe depois que o PostgreSQL passa no healthcheck.

### Contas de demonstração

Na primeira execução, com o banco vazio, são criados dois usuários com produtos de exemplo:

| Usuário | Senha      |
|---------|------------|
| alice   | senha123   |
| bob     | senha123   |

Para desativar, defina `SEED_DEMO_DATA: "false"` no `docker-compose.yml`.

### Parar e limpar

```bash
docker-compose down      # para os contêineres (dados mantidos)
docker-compose down -v   # para e apaga banco e fotos (volumes)
```

## Executar sem Docker (opcional)

Requer Java 21 e Maven. Sem variáveis de ambiente, a aplicação usa **H2 em memória** e salva as fotos em `./uploads`:

```bash
mvn spring-boot:run
# testes:
mvn test
```

## Funcionalidades (interface web)

| Página              | Descrição                                                   |
|---------------------|-------------------------------------------------------------|
| `/`                 | Vitrine com todos os produtos e busca por nome               |
| `/register`         | Cadastro (ganha 1000 GFCoin)                                 |
| `/login`            | Login                                                        |
| `/products/new`     | Anunciar produto: nome, descrição, preço, estoque e foto     |
| `/products/{id}`    | Detalhe do produto e botão **Comprar com GFCoin**            |
| `/me`               | Carteira: saldo, meus produtos, compras e vendas             |

Regras:
- Não é possível comprar o próprio produto.
- A compra exige saldo suficiente e estoque disponível. Cada compra leva 1 unidade.
- Fotos aceitas: JPG, PNG, GIF ou WEBP, até 5 MB. O formato é validado pelo conteúdo do arquivo, não pela extensão.

## API REST

A autenticação é **HTTP Basic**, com o usuário e a senha do cadastro. As respostas são em JSON.

| Método | Rota                         | Autenticação | Descrição                              |
|--------|------------------------------|--------------|----------------------------------------|
| POST   | `/api/auth/register`         | —            | Cadastra usuário `{username, password}` |
| GET    | `/api/me`                    | Basic        | Dados e saldo do usuário logado         |
| GET    | `/api/products?q=`           | —            | Lista produtos (filtro opcional)        |
| GET    | `/api/products/{id}`         | —            | Detalhe do produto                      |
| POST   | `/api/products`              | Basic        | Cria produto (multipart)                |
| POST   | `/api/products/{id}/buy`     | Basic        | Compra uma unidade                      |
| GET    | `/api/me/products`           | Basic        | Meus produtos                           |
| GET    | `/api/me/transactions`       | Basic        | Minhas compras e vendas                 |

Exemplos com `curl`:

```bash
# cadastrar
curl -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"carol","password":"senha123"}'

# criar produto com foto
curl -u carol:senha123 -X POST localhost:8080/api/products \
  -F name="Bicicleta" -F description="Aro 29, pouco uso" \
  -F price=300 -F stock=1 -F photo=@bike.jpg

# listar produtos
curl localhost:8080/api/products

# comprar (com outro usuário)
curl -u alice:senha123 -X POST localhost:8080/api/products/1/buy

# ver saldo
curl -u alice:senha123 localhost:8080/api/me
```

Os erros vêm no formato `{"status":400,"error":"Saldo insuficiente: ...","timestamp":"..."}`.

## Estrutura do projeto

```
gfcoin-shop/
├── Dockerfile                  # build multi-stage (Maven -> JRE 21)
├── docker-compose.yml          # app + PostgreSQL 16 + volumes
├── pom.xml
└── src/
    ├── main/java/com/gfcoin/shop/
    │   ├── GfcoinShopApplication.java
    │   ├── config/             # SecurityConfig, DataSeeder
    │   ├── controller/         # WebController (Thymeleaf), ApiController (REST), UploadController
    │   ├── dto/                # DTOs da API
    │   ├── model/              # User, Product, Transaction (JPA)
    │   ├── repository/         # Spring Data JPA
    │   └── service/            # UserService, ShopService (compra), StorageService (fotos)
    ├── main/resources/
    │   ├── application.properties
    │   ├── templates/          # páginas Thymeleaf
    │   ├── static/             # CSS e JS
    │   └── sample-images/      # fotos dos produtos de demonstração
    └── test/java/...           # testes de integração (H2)
```

## Configuração

| Variável                     | Padrão (local)                 | Docker                              |
|------------------------------|--------------------------------|-------------------------------------|
| `SPRING_DATASOURCE_URL`      | `jdbc:h2:mem:gfcoin`           | `jdbc:postgresql://db:5432/gfcoin`  |
| `SPRING_DATASOURCE_USERNAME` | `sa`                           | `gfcoin`                            |
| `SPRING_DATASOURCE_PASSWORD` | (vazio)                        | `gfcoin`                            |
| `UPLOAD_DIR`                 | `./uploads`                    | `/uploads`                          |
| `SEED_DEMO_DATA`             | `true`                         | `true`                              |

O saldo inicial pode ser alterado com `APP_INITIAL_BALANCE`, cujo padrão é `1000`.

> As credenciais do PostgreSQL no `docker-compose.yml` servem só para desenvolvimento local. Troque-as antes de expor a aplicação.
