package br.edu.mordor.semantica;

import br.edu.mordor.frontend.Frontend;
import br.edu.mordor.ast.AstBuilder;
import static org.junit.jupiter.api.Assertions.*;

abstract class BaseSemanticaTest {
    static Analise resolver(String fonte) {
        var r = new Frontend().analisarTexto(fonte);
        assertTrue(r.sucesso(), () -> r.errosLexicos() + " " + r.errosSintaticos());
        return ResolucaoNomes.resolver("teste.mrd", new AstBuilder().visitPrograma(r.arvore()));
    }

    static String programa(String declaracoes, String setup, String loop) {
        return "lûg ishi {}\n" + declaracoes + "\nash_durb ishi {" + setup + "}\ndurbatulûk ishi {\n" + loop + "\n}";
    }

    static void ok(Analise a) {
        assertTrue(a.sucesso(), () -> a.erros().toString());
    }

    static void erro(Analise a, String codigo) {
        var d = a.erros().stream().filter(e -> e.codigo().equals(codigo)).findFirst()
                .orElseThrow(() -> new AssertionError(codigo + " ausente em " + a.erros()));
        assertTrue(d.posicao().linha() > 0 && d.posicao().coluna() >= 0);
        assertTrue(d.toString().startsWith("teste.mrd:"));
        assertFalse(d.descricao().isBlank());
    }
}
