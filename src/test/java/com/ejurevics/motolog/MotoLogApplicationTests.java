package com.ejurevics.motolog;

import org.junit.jupiter.api.Test;

/** Reaproveita o contexto dos testes de integração (mesmo container, sem custo extra). */
class MotoLogApplicationTests extends IntegrationTest {

    /** Sobe o contexto inteiro: aplica as migrations e valida entidades e consultas JPQL contra o PostgreSQL. */
    @Test
    void contextLoads() {
    }
}
