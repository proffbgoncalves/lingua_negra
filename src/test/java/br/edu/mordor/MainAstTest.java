package br.edu.mordor;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class MainAstTest {
    private record Execucao(int codigo, String saida, String erros) {}

    private Execucao executar(String arquivo) {
        var out = System.out;
        var err = System.err;
        var texto = new ByteArrayOutputStream();
        var erros = new ByteArrayOutputStream();
        try (var stdout = new PrintStream(texto, true, StandardCharsets.UTF_8);
             var stderr = new PrintStream(erros, true, StandardCharsets.UTF_8)) {
            System.setOut(stdout);
            System.setErr(stderr);
            int codigo = Main.executar(new String[]{"--ast", arquivo});
            return new Execucao(codigo, texto.toString(StandardCharsets.UTF_8),
                    erros.toString(StandardCharsets.UTF_8));
        } finally {
            System.setOut(out);
            System.setErr(err);
        }
    }

    @Test
    void mostraFuncaoPrecedenciaELacoComChamada() {
        var r = executar("exemplos/etapa3.mrd");
        assertEquals(0, r.codigo(), r.erros());
        assertTrue(r.erros().isEmpty());
        String ast = r.saida();
        assertTrue(ast.startsWith("Programa @1:0\n"));
        assertTrue(ast.contains("rotinas[0]: Funcao @3:0 nome=dobro"));
        assertTrue(ast.contains("inicial: Binaria @12:20 operador=SOMA"));
        assertTrue(ast.contains("        direita: Binaria @12:24 operador=MULTIPLICACAO"));
        assertTrue(ast.contains("comandos[1]: Repetir @13:4"));
        assertTrue(ast.contains("        comandos[0]: Atribuicao @14:8"));
        assertTrue(ast.contains("          valor: Chamada @14:16 nome=dobro"));
        assertTrue(ast.contains("        comandos[1]: Impressao @15:8 formato=TEXTO_COM_QUEBRA"));
        assertFalse(ast.contains("<EOF>"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"lexicos/01-binario", "sintaticos/01-declaracao"})
    void falhaSemImprimirArvoreParcial(String exemplo) {
        var r = executar("src/test/resources/enunciado/" + exemplo + ".mrd");
        assertEquals(1, r.codigo());
        assertTrue(r.saida().isEmpty());
        assertTrue(r.erros().contains(exemplo.startsWith("lexicos") ? "[léxica]" : "[sintática]"));
    }
}
