package br.edu.mordor.frontend;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class SintaxeInvalidaTest {
    @ParameterizedTest
    @CsvSource({
        "01-bloco, 2:9, missing",
        "02-ordem, 2:0, mismatched input",
        "03-gimb, 4:4, extraneous input",
        "04-durb-at, 4:30, extraneous input",
        "05-thrak, 4:9, mismatched input"
    })
    void apontaPrimeiroErro(String nome, String posicao, String mensagem) throws IOException {
        var r = new Frontend().analisar(
            Path.of("src/test/resources/sintaxe/invalidos", nome + ".mrd"));
        assertTrue(r.errosLexicos().isEmpty());
        assertFalse(r.errosSintaticos().isEmpty());
        assertTrue(r.errosSintaticos().getFirst().contains(
            ":" + posicao + " [sintática] " + mensagem), r.errosSintaticos().toString());
    }
}
