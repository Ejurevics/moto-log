package com.ejurevics.motolog;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MotoLogApplicationTests {

    /** Sobe o contexto inteiro: aplica as migrations e valida entidades e consultas JPQL contra o PostgreSQL. */
    @Test
    void contextLoads() {
    }
}
