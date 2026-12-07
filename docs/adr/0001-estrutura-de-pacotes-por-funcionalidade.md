# ADR 0001: Estrutura de pacotes por funcionalidade

- **Status:** aceito
- **Data:** 04/12/2026

## Contexto

A API terá pelo menos duas funcionalidades de domínio (`Motorcycle` e `Maintenance`) e, mais adiante, autenticação. Cada funcionalidade tem controller, service, repository, entidade, DTOs e mapper. É preciso decidir como organizar esses arquivos em pacotes antes de escrever o primeiro CRUD.

## Opções

1. **Por camada:** pacotes `controller/`, `service/`, `repository/`, `dto/`, cada um com as classes de todas as funcionalidades.
   - Prós: padrão mais comum em cursos e tutoriais; fácil de reconhecer.
   - Contras: cada pacote mistura assuntos diferentes; mexer em uma funcionalidade exige navegar por vários pacotes; tudo precisa ser `public`.
2. **Por funcionalidade:** pacotes `motorcycle/`, `maintenance/` e `shared/`, cada um com suas próprias camadas dentro.
   - Prós: tudo de uma funcionalidade fica junto; permite esconder detalhes com visibilidade de pacote; escala melhor.
   - Contras: foge do que o curso mostra; exige critério para decidir o que vai em `shared/`.

## Decisão

Opção 2, **por funcionalidade**:

```text
com.ejurevics.motolog
├── motorcycle/    # entidade, repository, service, controller, mapper e DTOs de moto
├── maintenance/   # idem, para manutenção (Marco 2)
└── shared/        # código transversal: tratamento global de erros, configurações
```

As camadas (controller → service → repository, com DTOs entre controller e service) continuam existindo dentro de cada pacote.

## Consequências

- Adicionar uma funcionalidade nova é criar um pacote novo, sem tocar nos outros.
- Classes internas (como o mapper e o repository) podem ser package-private, deixando público só o que outras partes precisam.
- `shared/` deve conter só o que é realmente transversal; regra de negócio de uma funcionalidade nunca vai para lá.
