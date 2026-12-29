package com.ejurevics.motolog.auth;

/** Credenciais fictícias que batem com src/test/resources/config/application.yml. */
final class TestCredentials {

    static final String USERNAME = "teste";
    static final String PASSWORD = "senha-ficticia";

    private TestCredentials() {
    }

    static String json(String username, String password) {
        return """
                {"username": "%s", "password": "%s"}
                """.formatted(username, password);
    }
}
