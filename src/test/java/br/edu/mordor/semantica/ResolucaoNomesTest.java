package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class ResolucaoNomesTest extends BaseSemanticaTest {
    @Test void nomeInvisivelNoProprioInicializador() {
        var a = resolver(programa("", "", "ashuk x = x;"));
        erro(a, "N-NOME");
        assertEquals(new Posicao(5, 10), a.erros().getFirst().posicao());
    }

    @Test void aceitaChamadaAdiantadaEBlocosIrmaos() {
        var a = resolver(programa("durb ashuk f() ishi { thrakul g(); } durb ashuk g() ishi { thrakul 1; }",
                "ashuk x = f();", "ashuk x = g();"));
        ok(a);
        var retorno = (Retorno) a.programa().rotinas().getFirst().corpo().comandos().getFirst();
        assertSame(a.programa().rotinas().getLast(), a.simbolo(retorno.valor().orElseThrow()).origem());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ashuk x = 1; ashuk x = 2;", "ashuk x = 1; gimb ash ishi { ashuk x = 2; }",
            "ashuk posição = 1; ashuk posic\u0327a\u0303o = 2;"})
    void rejeitaSombreamento(String fonte) { erro(resolver(programa("", "", fonte)), "N-DUP"); }

    @Test void parametrosEGlobais() {
        erro(resolver(programa("durb ashuk f(ashuk n) ishi { ashuk n = 0; thrakul n; }", "", "")), "N-DUP");
        erro(resolver(programa("krimp ashuk a = b; krimp ashuk b = 2;", "", "")), "N-NOME");
        erro(resolver(programa("ashuk x = 0; durb ashuk x() ishi { thrakul 1; }", "", "")), "N-DUP");
    }

    @Test void escoposDoUlEDoPara() {
        erro(resolver(programa("", "", "gimb gimbatul ul x ishi {} gimb_burz ishi { x = 1; }")), "N-NOME");
        erro(resolver(programa("", "", "durb_nazg(ashuk i = 0; i < 1; i = i+1) ishi {} i = 2;")), "N-NOME");
    }
}
