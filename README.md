# Moto Log

API REST para registrar e consultar o histórico de manutenção de uma moto, com front-end web responsivo para usar pelo celular ou pelo computador.

[![CI](https://github.com/Ejurevics/moto-log/actions/workflows/ci.yml/badge.svg)](https://github.com/Ejurevics/moto-log/actions/workflows/ci.yml)
[![Licença: MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue.svg)](LICENSE)

> 🚧 **Em desenvolvimento.** Já dá pra cadastrar, listar, editar e excluir motos. O registro de manutenções chega no próximo marco.

## Stack

- **Backend:** Java 21, Spring Boot 4.2, Maven (via Maven Wrapper), Spring Data JPA, Bean Validation
- **Banco:** PostgreSQL 18, com migrations versionadas pelo Flyway
- **Documentação da API:** Swagger UI / OpenAPI (springdoc)
- **Observabilidade:** Spring Boot Actuator (`/actuator/health`)
- **Testes:** JUnit 5, Mockito
- **Infra:** Docker Compose, GitHub Actions, Dependabot
- **Front-end (planejado):** React, TypeScript, Vite, Tailwind

## Requisitos

- [JDK 21](https://adoptium.net/temurin/releases/?version=21)
- [Docker](https://docs.docker.com/get-docker/) com Docker Compose

O Maven não precisa estar instalado: o projeto usa o Maven Wrapper (`mvnw`).

## Como rodar

1. Clone o repositório e crie o arquivo de variáveis de ambiente a partir do exemplo. Depois, troque a senha no `.env`.

   ```bash
   git clone https://github.com/Ejurevics/moto-log.git
   cd moto-log
   cp .env.example .env
   ```

2. Suba o PostgreSQL:

   ```bash
   docker compose up -d
   ```

3. Inicie a API (no Windows, use `mvnw.cmd` no lugar de `./mvnw`):

   ```bash
   ./mvnw spring-boot:run
   ```

4. Confira se está tudo de pé:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

   Resposta esperada: `{"groups":["liveness","readiness"],"status":"UP"}`. O status só fica `UP` se a API conseguir falar com o banco.

5. Abra a documentação interativa em <http://localhost:8080/swagger-ui.html> para testar os endpoints pelo navegador.

## Uso

### Endpoints

| Método | Rota | Descrição | Sucesso | Erros |
| --- | --- | --- | --- | --- |
| `POST` | `/motorcycles` | Cadastra uma moto | `201` + header `Location` | `400`, `409` |
| `GET` | `/motorcycles` | Lista as motos | `200` | |
| `GET` | `/motorcycles/{id}` | Busca uma moto | `200` | `404` |
| `PUT` | `/motorcycles/{id}` | Edita uma moto | `200` | `400`, `404`, `409` |
| `DELETE` | `/motorcycles/{id}` | Exclui uma moto | `204` | `404` |

Especificação OpenAPI em JSON: <http://localhost:8080/v3/api-docs>.

### Exemplo

```bash
curl -X POST http://localhost:8080/motorcycles \
  -H "Content-Type: application/json" \
  -d '{"model": "Honda CG 160 Fan", "modelYear": 2020, "currentKm": 15300, "plate": "abc-1d23"}'
```

```json
{"id": 1, "model": "Honda CG 160 Fan", "modelYear": 2020, "currentKm": 15300, "plate": "ABC1D23"}
```

### Regras de validação

| Campo | Regra |
| --- | --- |
| `model` | Obrigatório, até 100 caracteres |
| `modelYear` | Obrigatório, de 1900 até o ano que vem |
| `currentKm` | Obrigatório, inteiro de 0 a 2.000.000 |
| `plate` | Opcional e única. Aceita o formato antigo (`ABC1234`) e o Mercosul (`ABC1D23`); hífen, espaços e minúsculas são normalizados |

### Erros

Os erros seguem o padrão [Problem Details (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457). Em erros de validação, o campo `errors` lista o problema de cada campo:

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
    MOTORCYCLE {
        bigint id PK
        varchar model "obrigatório"
        int model_year "1900 até o ano que vem"
        int current_km "0 a 2.000.000"
        varchar plate "opcional, única"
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
| `DB_URL` | API | URL JDBC de conexão | `jdbc:postgresql://localhost:5432/motolog` |

## Testes

Com o banco rodando (`docker compose up -d`):

```bash
./mvnw test
```

São testes unitários do service (JUnit 5 + Mockito, sem banco), testes da camada web (`@WebMvcTest`, cobrindo validação, status HTTP e formato dos erros) e um teste que sobe a aplicação inteira contra o banco, validando as migrations.

No CI (GitHub Actions), o build e os testes rodam em todo pull request, contra um PostgreSQL de serviço.

## Estrutura

```text
moto-log/
├── .github/
│   ├── workflows/ci.yml        # build e testes em todo PR
│   └── dependabot.yml          # atualização semanal de dependências
├── docs/adr/                   # decisões de arquitetura
├── src/
│   ├── main/
│   │   ├── java/com/ejurevics/motolog/
│   │   │   ├── motorcycle/     # entidade, repository, service, controller, DTOs e mapper de motos
│   │   │   └── shared/         # tratamento global de erros e configuração do OpenAPI
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/   # scripts SQL versionados (Flyway)
│   └── test/java/com/ejurevics/motolog/
├── docker-compose.yml          # PostgreSQL para desenvolvimento
├── .env.example                # modelo das variáveis de ambiente
└── pom.xml
```

O código é organizado **por funcionalidade**, cada uma com suas camadas de controller, service e repository.

### Decisões de arquitetura

- [ADR 0001: Estrutura de pacotes por funcionalidade](docs/adr/0001-estrutura-de-pacotes-por-funcionalidade.md)
- [ADR 0002: Migrations com Flyway](docs/adr/0002-migrations-com-flyway.md)

## Roadmap

- [x] Setup: projeto Spring Boot, PostgreSQL no Docker Compose, health check e CI
- [x] CRUD de motos
- [ ] Manutenções com regras de km e custo e filtro por período
- [ ] Testes de integração, Swagger e paginação
- [ ] Docker da API e release `v0.1.0`
- [ ] Login com Spring Security + JWT
- [ ] Deploy da API e do banco, com backup
- [ ] Front-end React + TypeScript responsivo

## Autor

Enzo Jurevics. [GitHub](https://github.com/Ejurevics)

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).
