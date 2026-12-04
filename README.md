# Moto Log

API REST para registrar e consultar o histórico de manutenção de uma moto, com front-end web responsivo para usar pelo celular ou pelo computador.

[![CI](https://github.com/Ejurevics/moto-log/actions/workflows/ci.yml/badge.svg)](https://github.com/Ejurevics/moto-log/actions/workflows/ci.yml)
[![Licença: MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue.svg)](LICENSE)

> 🚧 **Em desenvolvimento.** Por enquanto existe a base do projeto (banco, health check e CI). Os endpoints de motos e manutenções chegam nos próximos marcos.

## Stack

- **Backend:** Java 21, Spring Boot 4.2, Maven (via Maven Wrapper), Spring Data JPA, Bean Validation
- **Banco:** PostgreSQL 18, com migrations versionadas pelo Flyway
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

No CI (GitHub Actions), o build e os testes rodam em todo pull request, contra um PostgreSQL de serviço.

## Estrutura

```text
moto-log/
├── .github/
│   ├── workflows/ci.yml        # build e testes em todo PR
│   └── dependabot.yml          # atualização semanal de dependências
├── src/
│   ├── main/
│   │   ├── java/com/ejurevics/motolog/
│   │   └── resources/application.yml
│   └── test/java/com/ejurevics/motolog/
├── docker-compose.yml          # PostgreSQL para desenvolvimento
├── .env.example                # modelo das variáveis de ambiente
└── pom.xml
```

O código será organizado **por funcionalidade** (`motorcycle/`, `maintenance/`, `shared/`), cada uma com suas camadas de controller, service e repository.

## Roadmap

- [x] Setup: projeto Spring Boot, PostgreSQL no Docker Compose, health check e CI
- [ ] CRUD de motos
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
