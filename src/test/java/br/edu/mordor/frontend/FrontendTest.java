package br.edu.mordor.frontend;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrontendTest {
    private final Frontend frontend = new Frontend();
    private static final String MINIMO =
            "lûg ishi {} ash_durb ishi {} durbatulûk ishi {}";

    @Test
    void aceitaMinimo() {
        assertTrue(frontend.analisarTexto(MINIMO).sucesso());
    }

    @Test
    void apontaCaractereInvalido() {
        var r = frontend.analisarTexto("@ " + MINIMO);
        assertFalse(r.sucesso());
        assertTrue(r.errosLexicos().stream()
                .anyMatch(e -> e.contains(":1:0 [léxica]")));
    }

    @Test
    void exigeFechamentoDoBloco() {
        var r = frontend.analisarTexto(MINIMO.substring(0, MINIMO.length() - 1));
        assertTrue(r.errosLexicos().isEmpty());
        assertFalse(r.errosSintaticos().isEmpty());
    }
}
