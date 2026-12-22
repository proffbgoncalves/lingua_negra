package br.edu.mordor.frontend;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RegrasSintaticasTest {
    private final Frontend frontend = new Frontend();

    @ParameterizedTest
    @ValueSource(strings = {
        "lûg ishi {} ishi ash_durb {} durbatulûk ishi {}",
        "lûg ishi {} durb durb_burz f() {} ash_durb ishi {} durbatulûk ishi {}",
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { gimbul x ishi { gimb_ash 1 {} } }",
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { durb_gimb ash {} }",
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = a < b == c; }",
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = a == b < c; }",
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = a < b < c; }"
    })
    void rejeitaEstruturaInvalida(String programa) {
        var r = frontend.analisarTexto(programa);
        assertTrue(r.errosLexicos().isEmpty());
        assertFalse(r.errosSintaticos().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a < b agh b < c", "(a < b) == (c < d)", "a == b agh_ash c != d"})
    void aceitaComparacoesSeparadas(String expressao) {
        assertTrue(frontend.analisarTexto(
            "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = " + expressao + "; }").sucesso());
    }
}
