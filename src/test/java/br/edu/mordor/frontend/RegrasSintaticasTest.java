package br.edu.mordor.frontend;

import br.edu.mordor.MordorParser;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;
import org.junit.jupiter.api.Test;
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
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = a == b == c; }",
        "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = a < b < c; }"
    })
    void rejeitaEstruturaInvalida(String programa) {
        var r = frontend.analisarTexto(programa);
        assertTrue(r.errosLexicos().isEmpty());
        assertFalse(r.errosSintaticos().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"(a < b) == c", "a < b agh b < c", "(a < b) == (c < d)", "a == b agh_ash c != d"})
    void aceitaComparacoesSeparadas(String expressao) {
        assertTrue(frontend.analisarTexto(
            "lûg ishi {} ash_durb ishi {} durbatulûk ishi { x = " + expressao + "; }").sucesso());
    }

    private static final String PROGRAMA = "lûg ishi {} ash_durb ishi {} durbatulûk ishi { %s }";

    private void verificarErro(String fonte, int coluna) {
        var r = frontend.analisarTexto(fonte);
        assertTrue(r.errosLexicos().isEmpty(), r.errosLexicos().toString());
        assertFalse(r.errosSintaticos().isEmpty(), fonte);
        assertTrue(r.errosSintaticos().getFirst().contains(":1:" + coluna + " [sintática]"),
                r.errosSintaticos().toString());
    }

    // O marcador # indica o local em que o bloco deveria começar com ishi.
    @ParameterizedTest
    @ValueSource(strings = {
        "lûg #{} ash_durb ishi {} durbatulûk ishi {}",
        "lûg ishi {} ash_durb #{} durbatulûk ishi {}",
        "lûg ishi {} ash_durb ishi {} durbatulûk #{}",
        "lûg ishi {} durb ashuk f() #{ thrakul 1; } ash_durb ishi {} durbatulûk ishi {}",
        "lûg ishi {} durb durb_burz p() #{} ash_durb ishi {} durbatulûk ishi {}",
        "gimb ash #{}",
        "gimb gimbatul ul v #{}",
        "gimb ash ishi {} gimb_burz #{}",
        "gimbul x #{ gimb_ash 1 ishi {} }",
        "gimbul x ishi { gimb_ash 1 #{} }",
        "gimbul x ishi { gimb_ash 1 ishi {} gimb_burz #{} }",
        "durb_gimb ash #{}",
        "durb_nazg (;;) #{}",
        "durb_at #{} durb_gimb burzum;",
        "durb_ash 3 #{}"
    })
    void exigeIshiEmCadaBloco(String caso) {
        String marcado = caso.startsWith("lûg") ? caso : PROGRAMA.formatted(caso);
        int coluna = marcado.indexOf('#');
        String correto = marcado.replace("#", "ishi ");
        assertTrue(frontend.analisarTexto(correto).sucesso(), correto);
        verificarErro(marcado.replace("#", ""), coluna);
    }

    @ParameterizedTest
    @ValueSource(strings = {"thrak resultado #= 3;", "thrak #gimb ash ishi {}", "thrak #(mostrar(3));",
            "[ashuk<#x>; 3] v = [1,2,3];", "[ashuk<8#+8>; 3] v = [1,2,3];"})
    void rejeitaAcaoOuLarguraInvalida(String caso) {
        String marcado = PROGRAMA.formatted(caso);
        verificarErro(marcado.replace("#", ""), marcado.indexOf('#'));
    }

    private ParseTree arvore(String comando) {
        var r = frontend.analisarTexto(PROGRAMA.formatted(comando));
        assertTrue(r.sucesso(), r.errosSintaticos().toString());
        return r.arvore();
    }

    @Test
    void multiplicacaoFicaDentroDaSomaNaArvore() {
        var raiz = arvore("x = 1 + 2 * 3;");
        var soma = (MordorParser.ExpressaoAditivaContext)
                Trees.findAllRuleNodes(raiz, MordorParser.RULE_expressaoAditiva).iterator().next();
        assertEquals("1", soma.expressaoMultiplicativa(0).getText());
        assertEquals("+", soma.getChild(1).getText());
        var produto = soma.expressaoMultiplicativa(1);
        assertEquals("2", produto.expressaoUnaria(0).getText());
        assertEquals("*", produto.getChild(1).getText());
        assertEquals("3", produto.expressaoUnaria(1).getText());
    }

    @Test
    void vetorDistingueLarguraDoElementoEComprimento() {
        var raiz = arvore("[ashuk<16>; 3] v = [1, 2, 3];");
        var tipo = (MordorParser.TipoContext)
                Trees.findAllRuleNodes(raiz, MordorParser.RULE_tipo).iterator().next();
        assertEquals("16", tipo.tipoComLargura().INT_LITERAL().getText());
        assertEquals("3", tipo.INT_LITERAL().getText());
    }

    @Test
    void cabecalhoDoParaPreservaAsOitoCombinacoesOpcionais() {
        for (int m = 0; m < 8; m++) {
            boolean inicio = (m & 1) != 0, teste = (m & 2) != 0, passo = (m & 4) != 0;
            var raiz = arvore("durb_nazg (%s; %s; %s) ishi {}".formatted(
                    inicio ? "i = 0" : "", teste ? "i < 3" : "", passo ? "thrak avancar()" : ""));
            var para = (MordorParser.ComandoForContext)
                    Trees.findAllRuleNodes(raiz, MordorParser.RULE_comandoFor).iterator().next();
            assertEquals(inicio, para.inicializacaoFor() != null);
            assertEquals(teste, para.expressao() != null);
            assertEquals(passo, para.atualizacaoFor() != null);
        }
    }
}
