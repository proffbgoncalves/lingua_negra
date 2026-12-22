package br.edu.mordor.frontend;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class ConversaoTest {
    private ResultadoAnalise analisar(String expressao) {
        return new Frontend().analisarTexto(
            "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = " + expressao + "; }");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ashuk<16>(x)", "ashum<8>(y)", "ashuk(x)", "a < b"})
    void reconheceExpressao(String expressao) {
        assertTrue(analisar(expressao).sucesso());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ashuk<x>(y)", "ashuk < 3", "ashuk<1+2>(x)"})
    void rejeitaLarguraIncompletaOuNaoNumeral(String expressao) {
        var r = analisar(expressao);
        assertTrue(r.errosLexicos().isEmpty());
        assertFalse(r.errosSintaticos().isEmpty());
    }
}
