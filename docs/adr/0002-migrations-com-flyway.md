# ADR 0002: Migrations com Flyway

- **Status:** aceito
- **Data:** 04/12/2026

## Contexto

O schema do banco precisa ser criado e evoluído em todos os ambientes (máquina local, CI e produção). Em produção ficarão os dados reais da moto, então uma alteração de schema não pode apagar ou corromper dados sem controle.

## Opções

1. **`spring.jpa.hibernate.ddl-auto=update`:** o Hibernate cria e altera tabelas a partir das entidades ao iniciar.
   - Prós: zero configuração; rápido para protótipos.
   - Contras: sem histórico do que mudou; não remove colunas nem renomeia com segurança; pode falhar em silêncio; arriscado com dados reais.
2. **Flyway:** scripts SQL versionados (`V1__...sql`, `V2__...sql`) em `src/main/resources/db/migration`, aplicados em ordem e registrados na tabela `flyway_schema_history`.
   - Prós: schema versionado no Git e revisado em PR; igual em todos os ambientes; padrão de mercado.
   - Contras: é preciso escrever o SQL de cada mudança.

## Decisão

Opção 2, **Flyway**, com `spring.jpa.hibernate.ddl-auto=validate`: o Hibernate não altera o banco, só confere na inicialização se as entidades batem com as tabelas criadas pelo Flyway.

## Consequências

- Toda mudança de schema é uma nova migration; uma migration já aplicada **nunca** é editada.
- Se uma entidade divergir do schema, a aplicação falha ao subir, e o erro aparece cedo (inclusive no CI).
- Restrições importantes (como `CHECK` e `UNIQUE`) ficam também no banco, como segunda linha de defesa além da validação da API.
