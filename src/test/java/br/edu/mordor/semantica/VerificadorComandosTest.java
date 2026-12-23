package br.edu.mordor.semantica;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class VerificadorComandosTest extends BaseSemanticaTest {
    static Analise comandos(String fonte) {
        var a = resolver(fonte);
        ok(a);
        VerificadorTipos.verificar(a);
        VerificadorRecursos.verificar(a);
        VerificadorComandos.verificar(a);
        return a;
    }

    @ParameterizedTest
    @CsvSource(delimiter='|', value={
        "krimp ashuk a = 1; a = 2; | C-ESCRITA",
        "krimp [ashuk; 1] v = [1]; v[0] = 2; | C-ESCRITA",
        "ashuk x = 1; x = 2.0; | C-TIPO", "gimb 1 ishi {} | C-TIPO",
        "gimb ash ul x ishi {} | C-TIPO", "gimb gimbatul ul x ishi { x = 2; } | C-ESCRITA",
        "thrak krimp_nazg 1; | C-TIPO", "thrak thrak_ash 1.0; | C-TIPO",
        "thrak thrak_nazgul gimbatul; | C-IMPRESSAO",
        "thrak thrak_nazg gimb_nazgum; | C-IMPRESSAO",
        "gimbul 1 ishi { gimb_ash 1 ishi {} gimb_ash 0b1 ishi {} } | C-DUP",
        "gimbul 1.0 ishi { gimb_ash 1.0 ishi {} } | C-SELETOR",
        "ashuk x = 2; gimbul x ishi { gimb_ash x ishi {} } | C-CASO",
        "thrakul 1; | C-RETORNO", "thrak f(); | C-ARG", "thrak f(ash); | C-TIPO",
        "ashuk x = p(); | T-VAZIO"})
    void rejeita(String loop, String codigo) {
        var a = comandos(programa("durb ashuk f(ashuk x) ishi { thrakul x; } durb durb_burz p() ishi {}",
                "ash_nazg 9600;", loop));
        erro(a, codigo);
        assertEquals(5, a.erros().getFirst().posicao().linha());
    }

    @Test void caminhos() {
        String f = "durb ashuk f(ashuk n) ishi { ";
        ok(comandos(programa(f + "gimb n == 0 ishi { thrakul 1; } gimb_burz ishi { n = 2; thrakul n; }}",
                "", "thrak f(2);")));
        ok(comandos(programa(f + "gimbul n ishi { gimb_ash 1 ishi { thrakul 1; } gimb_burz ishi { thrakul 2; }}}", "", "")));
        erro(comandos(programa(f + "gimb ash ishi { thrakul n; }}", "", "")), "C-CAMINHO");
        erro(comandos(programa(f + "durb_ash 1 ishi { thrakul n; }}", "", "")), "C-CAMINHO");
        erro(comandos(programa(f + "thrakul; }", "", "")), "C-RETORNO");
        erro(comandos(programa(f + "thrakul ash; }", "", "")), "C-TIPO");
    }

    @Test void tiposDosRecursos() {
        String p = "lûg ishi { thrakat led = nazg(2): búrz; gimbat botao = nazg(3); } "
                + "durb durb_burz ligar(thrakat x) ishi { thrak thrak_burzash burz_ash ul x; } "
                + "ash_durb ishi {} durbatulûk ishi { thrak ligar(led); }";
        ok(comandos(p));
        erro(comandos(p.replace("ligar(led)", "ligar(botao)")), "C-TIPO");
        erro(comandos(p.replace("búrz", "1")), "C-TIPO");
        erro(comandos(p.replace("thrak ligar(led);", "led = led;")), "C-ESCRITA");
    }

    @Test void programaCompleto() throws Exception {
        ok(comandos(Files.readString(Path.of("src/test/resources/enunciado/validos/completo.mrd"))));
    }
}
