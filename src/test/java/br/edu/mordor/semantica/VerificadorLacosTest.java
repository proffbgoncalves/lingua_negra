package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class VerificadorLacosTest extends BaseSemanticaTest {
    private Analise analisar(String fonte) {
        var a = VerificadorComandosTest.comandos(fonte);
        VerificadorLacos.verificar(a);
        return a;
    }

    @ParameterizedTest
    @CsvSource(delimiter='|', value={
        "krimp_durb; | R-SALTO", "thrak_durb; | R-SALTO",
        "gimbul 1 ishi { gimb_ash 1 ishi { krimp_durb; }} | R-SALTO",
        "durb_gimb 1 ishi {} | R-COND", "durb_at ishi {} durb_gimb 0; | R-COND",
        "durb_nazg (;1;) ishi {} | R-COND", "durb_ash -1 ishi {} | R-COUNT",
        "durb_ash 1.0 ishi {} | R-TIPO", "[ashuk; 2] x = [1]; | V-LISTA",
        "[ashuk; 3] x = [1,2,3]; x[3] = 0; | V-INDEX",
        "[ashuk; 3] x = [1,2,3]; ashuk y = x[-1]; | V-INDEX",
        "[ashuk; 3] x = [1,2,3]; x[ash] = 0; | V-TIPO",
        "krimp ashuk x = 1; durb_nazg (;; x = 2) ishi {} | C-ESCRITA"})
    void erros(String corpo, String codigo) {
        var a = analisar(programa("", "", corpo));
        erro(a, codigo);
        assertEquals(5, a.erros().getFirst().posicao().linha());
    }

    @Test void destinoMaisInternoAtravessaSelecao() {
        var a = analisar(programa("", "", "durb_nazg (;;) ishi { durb_ash 0 ishi { "
                + "gimbul 1 ishi { gimb_ash 1 ishi { thrak_durb; }}} krimp_durb; }"));
        ok(a);
        var externo = (Para) a.programa().loop().comandos().getFirst();
        var interno = (Repetir) externo.corpo().comandos().getFirst();
        var escolha = (Selecao) interno.corpo().comandos().getFirst();
        var salto = escolha.casos().getFirst().corpo().comandos().getFirst();
        assertSame(interno, a.destino(salto).orElseThrow());
        assertSame(externo, a.destino(externo.corpo().comandos().getLast()).orElseThrow());
    }

    @Test void vetoresPorValor() {
        String f = "durb [ashuk; 2] copia([ashuk; 2] x) ishi { x[0] = 1; thrakul x; }";
        ok(analisar(programa(f, "", "[ashuk; 2] a = [0,1]; [ashuk; 2] b = copia(a);")));
        erro(analisar(programa(f, "", "[ashuk; 1] a = [0]; thrak copia(a);")), "C-TIPO");
        erro(resolver(programa("", "", "[ashuk; 0] a = [1];")), "V-TAMANHO");
        erro(resolver(programa("", "", "[ashuk; 257] a = [1];")), "V-TAMANHO");
        ok(analisar(programa("", "", "[ashuk; 2] v = [0,1]; ashuk i = 1; v[i] = v[0];")));
    }

    @Test void instantes() {
        String g = "nazgum<gimb_nazgum> a; nazgum<gimb_nazgum> b;";
        ok(analisar(programa(g, "ash_nazg 9600; a = gimb_nazgum; b = a;", "a = b;")));
        erro(analisar(programa(g, "a = gimb_nazgum;", "")), "T-INSTANTE");
        erro(analisar(programa(g, "a = b; b = gimb_nazgum;", "")), "T-LEITURA");
        erro(analisar(programa(g, "gimb ash ishi { a = gimb_nazgum; }", "")), "T-ORDEM");
        erro(analisar(programa(g + " durb nazgum<gimb_nazgum> agora() ishi { thrakul gimb_nazgum; }",
                "a = agora(); b = a;", "")), "T-CHAMADA");
    }

    @Test void ciclosDeChamadas() {
        String f = "durb ashuk f() ishi { thrakul g(); }";
        erro(analisar(programa(f.replace("g()", "f()"), "", "")), "C-RECURSAO");
        erro(analisar(programa(f + " durb ashuk g() ishi { thrakul f(); }", "", "")), "C-RECURSAO");
        ok(analisar(programa(f + " durb ashuk g() ishi { thrakul 1; }", "", "")));
    }

    @Test void exemplosCompletos() throws Exception {
        for (var nome : new String[]{"exemplos/etapa3.mrd", "src/test/resources/enunciado/validos/completo.mrd"}) {
            ok(analisar(Files.readString(Path.of(nome))));
        }
    }
}
