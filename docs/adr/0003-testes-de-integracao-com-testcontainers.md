# ADR 0003: Testes de integração com Testcontainers

- **Status:** aceito
- **Data:** 07/12/2026

## Contexto

As regras de km dependem de consultas JPQL (maior km antes de uma data, menor km depois) e de restrições do banco (`CHECK`, `UNIQUE`, FK `RESTRICT`). Testes unitários com Mockito não exercitam nada disso. É preciso testar a aplicação inteira contra um banco real, de forma automática, local e no CI.

## Opções

1. **H2 em memória:** banco Java embutido que sobe junto com os testes.
   - Prós: muito rápido; não precisa de Docker.
   - Contras: não é PostgreSQL. A migration V1 usa o operador de regex `~` no `CHECK` da placa, que o H2 não suporta; seria preciso manter migrations diferentes para teste. Um teste pode passar no H2 e falhar em produção.
2. **Testcontainers:** os testes sobem um container `postgres:18-alpine` descartável e o destroem ao final.
   - Prós: mesmo banco e mesma versão de produção, com as mesmas migrations; integração nativa no Spring Boot (`@ServiceConnection`); cada execução começa com um banco limpo, sem depender do `docker compose` nem do `.env`.
   - Contras: exige Docker na máquina e no CI; a primeira execução baixa a imagem.

## Decisão

Opção 2, **Testcontainers** com PostgreSQL 18. A configuração do container fica em uma classe `@TestConfiguration` reutilizada pelos testes que sobem o contexto completo.

## Consequências

- `./mvnw test` precisa só do Docker rodando; o banco de desenvolvimento (com dados reais) nunca é tocado pelos testes.
- O CI deixa de declarar um PostgreSQL de serviço: o próprio teste sobe o container no runner do GitHub Actions.
- Os testes de integração são mais lentos que os unitários, então ficam concentrados nos fluxos principais e nas consultas; validações de campo continuam nos testes de `@WebMvcTest`.
