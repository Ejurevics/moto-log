# Changelog

Todas as mudanças relevantes do projeto são registradas aqui.

O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o projeto usa [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Não publicado]

### Adicionado

- Login com `POST /auth/login`, que devolve um token JWT com validade de 12 horas (configurável).
- Variáveis `AUTH_USERNAME`, `AUTH_PASSWORD_HASH`, `JWT_SECRET` e `JWT_EXPIRATION`. Sem as três primeiras, a API não sobe.

### Alterado

- **Incompatível:** todos os endpoints de motos e manutenções agora exigem o token no header `Authorization` e respondem `401` sem ele. Health e Swagger continuam públicos.

## [0.1.0] - 2026-12-07

Primeira versão do backend.

### Adicionado

- CRUD de motos (`/motorcycles`) com modelo, ano, km atual e placa opcional e única, aceitando o formato antigo e o Mercosul.
- Manutenções por moto (`/motorcycles/{id}/maintenances`) com data, km, tipo, custo e observação, mais filtro por período.
- Regra do km: ordenando por data, o km das manutenções nunca diminui, inclusive em lançamentos retroativos e edições. Uma manutenção com km maior atualiza o km da moto.
- Moto com manutenções não pode ser excluída (`409`).
- Paginação das listagens com `page` e `size` (padrão 20, máximo 100).
- Erros no padrão Problem Details (RFC 9457), com mensagens de validação em português.
- Documentação interativa com Swagger UI / OpenAPI.
- Health check em `/actuator/health`.
- Migrations versionadas com Flyway.
- Testes unitários, de camada web e de integração com Testcontainers (PostgreSQL 18).
- Imagem Docker multi-stage, sem root, e `docker compose` subindo API e banco.
- CI com build, testes, build da imagem, CodeQL e revisão de dependências. Dependabot semanal.
- Política de segurança (`SECURITY.md`).

[Não publicado]: https://github.com/Ejurevics/moto-log/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/Ejurevics/moto-log/releases/tag/v0.1.0
