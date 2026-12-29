# Moto Log

API REST para registrar e consultar o histórico de manutenção de uma moto, com front-end web responsivo para usar pelo celular ou pelo computador.

[![CI](https://github.com/Ejurevics/moto-log/actions/workflows/ci.yml/badge.svg)](https://github.com/Ejurevics/moto-log/actions/workflows/ci.yml)
[![Licença: MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue.svg)](LICENSE)

> 🚧 **Em desenvolvimento.** O backend já cadastra motos e registra manutenções com regras de km, filtro por período e paginação, com testes de integração contra PostgreSQL real. A API roda em Docker com um comando. Versão atual: `v0.1.0` (veja o [CHANGELOG](CHANGELOG.md)). Na `develop`, a API já exige login. Próximo passo: deploy.

## Stack

- **Backend:** Java 21, Spring Boot 4.2, Maven (via Maven Wrapper), Spring Data JPA, Bean Validation, Spring Security (JWT)
- **Banco:** PostgreSQL 18, com migrations versionadas pelo Flyway
- **Documentação da API:** Swagger UI / OpenAPI (springdoc)
- **Observabilidade:** Spring Boot Actuator (`/actuator/health`)
- **Testes:** JUnit 5, Mockito, MockMvc, Testcontainers (PostgreSQL real nos testes de integração)
- **Infra:** Docker (imagem multi-stage), Docker Compose, GitHub Actions, Dependabot
- **Front-end (planejado):** React, TypeScript, Vite, Tailwind

## Requisitos

- [Docker](https://docs.docker.com/get-docker/) com Docker Compose
- [JDK 21](https://adoptium.net/temurin/releases/?version=21), só para rodar a API fora do Docker ou rodar os testes

O Maven não precisa estar instalado: o projeto usa o Maven Wrapper (`mvnw`).

## Como rodar

1. Clone o repositório e crie o arquivo de variáveis de ambiente a partir do exemplo. Depois, troque a senha do banco no `.env`.

   ```bash
   git clone https://github.com/Ejurevics/moto-log.git
   cd moto-log
   cp .env.example .env
   ```

2. Configure o login no `.env`. Sem isso a API não sobe.

   Gere o hash da senha. O comando pergunta a senha e mostra `usuario:hash`; copie só o que vem depois dos dois-pontos para `AUTH_PASSWORD_HASH`:

   ```bash
   docker run --rm -it httpd:2.4-alpine htpasswd -nBC 12 usuario
   ```

   Gere a chave que assina os tokens e copie para `JWT_SECRET`:

   ```bash
   docker run --rm httpd:2.4-alpine sh -c "head -c 48 /dev/urandom | base64"
   ```

   Escolha o usuário em `AUTH_USERNAME`. Não use aspas em nenhum dos três valores. O `docker compose` pode avisar que uma variável do hash não está definida, por causa do `$`: pode ignorar, o hash chega inteiro à API.

3. Suba o banco e a API:

   ```bash
   docker compose up -d --build
   ```

   O `--build` gera a imagem da API a partir do código. Na primeira vez demora alguns minutos.

4. Confira se está tudo de pé:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

   Resposta esperada: `{"groups":["liveness","readiness"],"status":"UP"}`. O status só fica `UP` se a API conseguir falar com o banco.

5. Abra a documentação interativa em <http://localhost:8080/swagger-ui.html>. A página é pública, mas os endpoints de dados respondem `401` sem o token.

Para parar, use `docker compose down`. Os dados ficam guardados no volume `postgres-data`.

### Desenvolvimento sem o container da API

Para rodar a API pela IDE ou pelo Maven, suba só o banco (no Windows, use `mvnw.cmd` no lugar de `./mvnw`):

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

## Uso

### Login

Todos os endpoints de dados exigem um token. Para obter um:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "usuario", "password": "sua-senha"}'
```

```json
{"accessToken": "eyJhbGciOi...", "tokenType": "Bearer", "expiresIn": 43200}
```

Guarde o token em uma variável para usar nos exemplos abaixo:

```bash
TOKEN="cole-o-accessToken-aqui"
```

O token vale 12 horas. Depois disso a API responde `401` e é preciso entrar de novo.

### Endpoints

| Método | Rota | Descrição | Sucesso | Erros |
| --- | --- | --- | --- | --- |
| `POST` | `/auth/login` | Troca usuário e senha por um token (pública) | `200` | `400`, `401` |

As rotas abaixo exigem o header `Authorization: Bearer <token>` e respondem `401` sem ele.

**Motos**

| Método | Rota | Descrição | Sucesso | Erros |
| --- | --- | --- | --- | --- |
| `POST` | `/motorcycles` | Cadastra uma moto | `201` + header `Location` | `400`, `409` |
| `GET` | `/motorcycles` | Lista as motos | `200` | |
| `GET` | `/motorcycles/{id}` | Busca uma moto | `200` | `404` |
| `PUT` | `/motorcycles/{id}` | Edita uma moto | `200` | `400`, `404`, `409`, `422` |
| `DELETE` | `/motorcycles/{id}` | Exclui uma moto sem manutenções | `204` | `404`, `409` |

**Manutenções de uma moto**

| Método | Rota | Descrição | Sucesso | Erros |
| --- | --- | --- | --- | --- |
| `POST` | `/motorcycles/{id}/maintenances` | Registra uma manutenção | `201` + header `Location` | `400`, `404`, `422` |
| `GET` | `/motorcycles/{id}/maintenances?from=&to=` | Lista, da mais recente para a mais antiga, com período opcional | `200` | `400`, `404` |
| `GET` | `/motorcycles/{id}/maintenances/{maintenanceId}` | Busca uma manutenção | `200` | `404` |
| `PUT` | `/motorcycles/{id}/maintenances/{maintenanceId}` | Edita uma manutenção | `200` | `400`, `404`, `422` |
| `DELETE` | `/motorcycles/{id}/maintenances/{maintenanceId}` | Exclui uma manutenção | `204` | `404` |

Especificação OpenAPI em JSON: <http://localhost:8080/v3/api-docs>.

### Paginação

As listagens são paginadas com os parâmetros `page` (de `0` a `1000000`) e `size` (padrão `20`, máximo `100`; valores maiores viram `100`). A ordenação é fixa: motos por modelo (A→Z) e manutenções da mais recente para a mais antiga.

```bash
curl "http://localhost:8080/motorcycles?page=0&size=20" -H "Authorization: Bearer $TOKEN"
```

```json
{
  "content": [{"id": 1, "model": "Honda CG 160 Fan", "modelYear": 2020, "currentKm": 15300, "plate": "ABC1D23"}],
  "page": {"size": 20, "number": 0, "totalElements": 1, "totalPages": 1}
}
```

### Exemplo

Cadastrar uma moto:

```bash
curl -X POST http://localhost:8080/motorcycles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"model": "Honda CG 160 Fan", "modelYear": 2020, "currentKm": 15300, "plate": "abc-1d23"}'
```

```json
{"id": 1, "model": "Honda CG 160 Fan", "modelYear": 2020, "currentKm": 15300, "plate": "ABC1D23"}
```

Registrar uma troca de óleo e listar as manutenções de 2026:

```bash
curl -X POST http://localhost:8080/motorcycles/1/maintenances \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"serviceDate": "2026-11-20", "km": 16000, "type": "OIL_CHANGE", "cost": 89.90, "notes": "Óleo 10W30"}'

curl "http://localhost:8080/motorcycles/1/maintenances?from=2026-01-01&to=2026-12-31" \
  -H "Authorization: Bearer $TOKEN"
```

### Regras de negócio

**Moto**

| Campo | Regra |
| --- | --- |
| `model` | Obrigatório, até 100 caracteres |
| `modelYear` | Obrigatório, de 1900 até o ano que vem |
| `currentKm` | Obrigatório, inteiro de 0 a 2.000.000. Não pode ser menor que o km da manutenção de maior km (`422`) |
| `plate` | Opcional e única. Aceita o formato antigo (`ABC1234`) e o Mercosul (`ABC1D23`); hífen, espaços e minúsculas são normalizados |

Uma moto com manutenções registradas não pode ser excluída (`409`): o histórico é preservado.

**Manutenção**

| Campo | Regra |
| --- | --- |
| `serviceDate` | Obrigatória, no formato `AAAA-MM-DD`, de 1900 até hoje |
| `km` | Obrigatório, inteiro de 0 a 2.000.000, respeitando a ordem cronológica (veja abaixo) |
| `type` | Obrigatório: `OIL_CHANGE`, `CHAIN_KIT`, `TIRES`, `BRAKES`, `FILTERS`, `SPARK_PLUG`, `BATTERY`, `GENERAL_REVIEW` ou `OTHER` |
| `cost` | Obrigatório, maior ou igual a zero, até 2 casas decimais (zero para serviços na garantia) |
| `notes` | Opcional, até 500 caracteres |

**Regra do km:** ordenando as manutenções de uma moto por data, o km nunca diminui. Uma manutenção pode ser lançada em qualquer data, inclusive retroativa, desde que o km fique entre o da manutenção anterior e o da seguinte. Por exemplo, entre uma de 01/03 com 10.000 km e uma de 01/06 com 12.000 km, uma nova em 01/04 precisa ter de 10.000 a 12.000 km. Se não respeitar, a API responde `422`.

Se a manutenção tiver km maior que o km atual da moto, o km da moto é atualizado automaticamente. Excluir uma manutenção nunca reduz o km da moto.

### Erros

Os erros seguem o padrão [Problem Details (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457):

| Status | Quando |
| --- | --- |
| `400` | Dados inválidos, JSON malformado, paginação inválida ou período com `from` depois de `to` |
| `401` | Token ausente, inválido ou vencido, ou usuário e senha errados no login |
| `404` | Moto ou manutenção não encontrada |
| `409` | Placa já cadastrada ou exclusão de moto com histórico |
| `422` | Regra de negócio violada (sequência de km) |
| `500` | Erro inesperado (detalhes só no log da aplicação) |

Em erros de validação, o campo `errors` lista o problema de cada campo:

```json
{
  "status": 400,
  "title": "Dados inválidos",
  "detail": "Um ou mais campos são inválidos.",
  "errors": {"model": "não deve estar em branco", "plate": "deve estar no formato ABC1234 ou ABC1D23"}
}
```

### Modelo de dados

```mermaid
erDiagram
    MOTORCYCLE ||--o{ MAINTENANCE : "tem"
    MOTORCYCLE {
        bigint id PK
        varchar model "obrigatório"
        int model_year "1900 até o ano que vem"
        int current_km "0 a 2.000.000"
        varchar plate "opcional, única"
    }
    MAINTENANCE {
        bigint id PK
        bigint motorcycle_id FK
        date service_date "sem data futura"
        int km "ordem cronológica"
        varchar type "enum"
        numeric cost "maior ou igual a 0"
        varchar notes "opcional"
    }
```

## Configuração

A API lê a configuração de variáveis de ambiente. Em desenvolvimento, elas vêm do arquivo `.env` na raiz, que **não** vai para o Git. Use o [`.env.example`](.env.example) como modelo.

| Variável | Usado por | Descrição | Exemplo |
| --- | --- | --- | --- |
| `DB_NAME` | Docker Compose | Nome do banco criado no container | `motolog` |
| `DB_USERNAME` | Compose e API | Usuário do banco | `motolog` |
| `DB_PASSWORD` | Compose e API | Senha do banco | `troque-esta-senha` |
| `DB_PORT` | Docker Compose | Porta exposta na sua máquina (padrão `5432`) | `5432` |
| `DB_URL` | API fora do Docker | URL JDBC de conexão. No compose, a API usa `jdbc:postgresql://postgres:5432/${DB_NAME}` | `jdbc:postgresql://localhost:5432/motolog` |
| `AUTH_USERNAME` | API | Usuário do login | `usuario` |
| `AUTH_PASSWORD_HASH` | API | Hash BCrypt da senha do login | `$2y$12$...` |
| `JWT_SECRET` | API | Chave que assina os tokens, com pelo menos 32 bytes. Trocá-la invalida todos os tokens | gerada no passo 2 |
| `JWT_EXPIRATION` | API | Validade do token (padrão `12h`) | `12h` |
| `API_PORT` | Docker Compose | Porta da API na sua máquina (padrão `8080`) | `8080` |

## Testes

Basta o Docker estar rodando; não é preciso `docker compose` nem `.env`:

```bash
./mvnw test
```

Os testes de integração usam o [Testcontainers](https://testcontainers.com/) para subir um PostgreSQL 18 descartável, aplicar as migrations e destruí-lo no fim. O banco de desenvolvimento nunca é tocado.

| Tipo | O que cobre | Ferramentas |
| --- | --- | --- |
| Unitários de service | Regras de negócio isoladas (placa, km, períodos, paginação) | JUnit 5, Mockito |
| Camada web | Validação, status HTTP, formato JSON e dos erros | `@WebMvcTest`, MockMvc |
| Integração | Fluxos completos via HTTP com banco real: login e proteção dos endpoints, consultas da regra de km, filtro por período, paginação e restrições | `@SpringBootTest`, MockMvc, Testcontainers |

No CI (GitHub Actions), o build, todos os testes e o build da imagem Docker rodam em todo pull request. Também rodam a análise estática do [CodeQL](https://codeql.github.com/) (código Java e workflows) e a revisão de dependências, que bloqueia dependências com vulnerabilidade alta ou crítica.

## Estrutura

```text
moto-log/
├── .github/
│   ├── workflows/
│   │   ├── ci.yml              # build, testes e imagem Docker em todo PR
│   │   ├── codeql.yml          # análise estática de segurança
│   │   └── dependency-review.yml # bloqueia dependências vulneráveis
│   └── dependabot.yml          # atualização semanal de dependências
├── docs/adr/                   # decisões de arquitetura
├── src/
│   ├── main/
│   │   ├── java/com/ejurevics/motolog/
│   │   │   ├── motorcycle/     # entidade, repository, service, controller, DTOs e mapper de motos
│   │   │   ├── maintenance/    # idem para manutenções, incluindo a regra de km
│   │   │   ├── auth/           # login, token JWT e regras de acesso
│   │   │   └── shared/         # tratamento global de erros, paginação e configuração do OpenAPI
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/   # scripts SQL versionados (Flyway)
│   └── test/java/com/ejurevics/motolog/
├── Dockerfile                  # imagem da API (build multi-stage)
├── docker-compose.yml          # PostgreSQL + API
├── .env.example                # modelo das variáveis de ambiente
├── SECURITY.md                 # como reportar vulnerabilidades
├── CHANGELOG.md                # o que mudou em cada versão
└── pom.xml
```

O código é organizado **por funcionalidade**, cada uma com suas camadas de controller, service e repository.

### Decisões de arquitetura

- [ADR 0001: Estrutura de pacotes por funcionalidade](docs/adr/0001-estrutura-de-pacotes-por-funcionalidade.md)
- [ADR 0002: Migrations com Flyway](docs/adr/0002-migrations-com-flyway.md)
- [ADR 0003: Testes de integração com Testcontainers](docs/adr/0003-testes-de-integracao-com-testcontainers.md)
- [ADR 0004: Autenticação com JWT e usuário único na configuração](docs/adr/0004-autenticacao-com-jwt.md)

## Segurança

Encontrou uma vulnerabilidade? Não abra issue pública: veja como reportar em [SECURITY.md](SECURITY.md).

## Roadmap

- [x] Setup: projeto Spring Boot, PostgreSQL no Docker Compose, health check e CI
- [x] CRUD de motos
- [x] Manutenções com regras de km e custo e filtro por período
- [x] Testes de integração, Swagger e paginação
- [x] Docker da API e release `v0.1.0`
- [x] Login com Spring Security + JWT
- [ ] CORS para o front-end e login pelo Swagger
- [ ] Deploy da API e do banco, com backup
- [ ] Front-end React + TypeScript responsivo

## Autor

Enzo Jurevics. [GitHub](https://github.com/Ejurevics)

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).
