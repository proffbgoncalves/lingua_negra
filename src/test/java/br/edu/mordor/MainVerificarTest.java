package br.edu.mordor;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class MainVerificarTest {
    private record Execucao(int codigo, String saida, String erros) {}

    @TempDir
    Path pasta;

    private static Execucao executar(String... args) {
        var out = System.out;
        var err = System.err;
        var texto = new ByteArrayOutputStream();
        var erros = new ByteArrayOutputStream();
        try (var stdout = new PrintStream(texto, true, StandardCharsets.UTF_8);
             var stderr = new PrintStream(erros, true, StandardCharsets.UTF_8)) {
            System.setOut(stdout);
            System.setErr(stderr);
            int codigo = Main.executar(args);
            return new Execucao(codigo, texto.toString(StandardCharsets.UTF_8),
                    erros.toString(StandardCharsets.UTF_8));
        } finally {
            System.setOut(out);
            System.setErr(err);
        }
    }

    /** O recurso fica na linha 1 e o corpo do laço principal, na linha 4, coluna 0. */
    private Path programa(String recurso, String loop) throws IOException {
        return Files.writeString(pasta.resolve("teste.mrd"),
                "lûg ishi {" + recurso + "}\nash_durb ishi {}\ndurbatulûk ishi {\n" + loop + "\n}\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "exemplos/minimo.mrd", "exemplos/etapa3.mrd",
        "src/test/resources/enunciado/validos/media.mrd",
        "src/test/resources/enunciado/validos/rotinas.mrd",
        "src/test/resources/enunciado/validos/completo.mrd"
    })
    void aceitaProgramaValido(String arquivo) {
        var r = executar("--verificar", arquivo);
        assertEquals(0, r.codigo(), r.erros());
        assertEquals("", r.erros());
        assertEquals("Nenhum erro encontrado.", r.saida().strip());
    }

    // Um erro de cada verificador, na ordem em que eles são executados.
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "``                       | x = 1;                    | 4:0  | N-NOME",
        "``                       | ashuk x = 256;            | 4:10 | I-RANGE",
        "gimbat b = nazg(70);     | ``                        | 1:21 | P-FAIXA",
        "``                       | krimp ashuk x = 1; x = 2; | 4:19 | C-ESCRITA",
        "``                       | krimp_durb;               | 4:0  | R-SALTO"
    })
    void informaErroSemantico(String recurso, String loop, String posicao, String codigo) throws IOException {
        var arquivo = programa(recurso, loop);
        var r = executar("--verificar", arquivo.toString());
        assertEquals(1, r.codigo());
        assertEquals("", r.saida());
        assertEquals(1, r.erros().lines().count(), r.erros());
        assertTrue(r.erros().startsWith(arquivo + ":" + posicao + " [semântica] " + codigo + " "), r.erros());
    }

    @Test
    void paraNaPrimeiraFaseComErro() throws IOException {
        var r = executar("--verificar", programa("", "x = 1; ashuk y = 256; krimp_durb;").toString());
        assertEquals(1, r.codigo());
        assertEquals(1, r.erros().lines().count(), r.erros());
        assertTrue(r.erros().contains("N-NOME"), r.erros());
    }

    @ParameterizedTest
    @CsvSource({
        "lexicos/01-binario, 4:18 [léxica]",
        "sintaticos/01-declaracao, 5:0 [sintática]"
    })
    void naoVerificaSemanticaDeProgramaMalFormado(String exemplo, String posicaoEFase) {
        var arquivo = Path.of("src/test/resources/enunciado", exemplo + ".mrd");
        var r = executar("--verificar", arquivo.toString());
        assertEquals(1, r.codigo());
        assertEquals("", r.saida());
        assertTrue(r.erros().startsWith(arquivo + ":" + posicaoEFase), r.erros());
        assertFalse(r.erros().contains("[semântica]"), r.erros());
    }

    @ParameterizedTest
    @ValueSource(strings = {"--tokens", "--arvore", "--ast"})
    void outrasOpcoesNaoVerificamSemantica(String opcao) throws IOException {
        var r = executar(opcao, programa("", "krimp_durb;").toString());
        assertEquals(0, r.codigo(), r.erros());
        assertEquals("", r.erros());
        assertFalse(r.saida().isBlank());
    }

    @Test
    void arquivoInexistente() {
        var r = executar("--verificar", pasta.resolve("nada.mrd").toString());
        assertEquals(1, r.codigo());
        assertFalse(r.erros().isBlank());
    }

    @Test
    void usoIncorreto() {
        assertEquals(2, executar("--verificar").codigo());
        var r = executar("--outra", "exemplos/minimo.mrd");
        assertEquals(2, r.codigo());
        assertTrue(r.erros().contains("--verificar"));
    }
}
