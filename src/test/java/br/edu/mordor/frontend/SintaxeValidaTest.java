package br.edu.mordor.frontend;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class SintaxeValidaTest {
    @ParameterizedTest
    @CsvSource({
        "01-expressoes, tipoComLargura expressaoAditiva expressaoMultiplicativa",
        "02-rotinas, declaracaoFuncao declaracaoProcedimento chamada comandoReturn",
        "03-decisoes, comandoIf comandoSwitch casoSwitch defaultSwitch",
        "04-lacos, comandoWhile comandoFor comandoDoWhile comandoRepeat comandoBreak comandoContinue",
        "05-recursos, declaracaoRecurso pino comandoAcao expressaoPosFixa"
    })
    void reconhecePrograma(String nome, String regras) throws IOException {
        var dados = new Frontend().inspecionar(
            Path.of("src/test/resources/sintaxe/validos", nome + ".mrd"));
        var r = dados.resultado();
        assertTrue(r.sucesso(), () -> r.errosLexicos() + " " + r.errosSintaticos());
        var arvore = r.arvore().toStringTree(dados.parser());
        for (String regra : regras.split(" ")) {
            assertTrue(arvore.contains("(" + regra + " "), regra);
        }
        assertNotNull(r.arvore().EOF());
    }
}
