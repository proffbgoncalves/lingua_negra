package br.edu.mordor.ast;

import static br.edu.mordor.ast.Ast.*;
import br.edu.mordor.frontend.Frontend;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class AstBuilderTest {
    private final Frontend frontend = new Frontend();
    private final AstBuilder builder = new AstBuilder();

    private Expressao expr(String texto) {
        var r = frontend.analisarTexto("lûg ishi {}\nash_durb ishi {}\ndurbatulûk ishi {\nashuk y = " + texto + ";\n}");
        assertTrue(r.sucesso());
        var local = r.arvore().blocoLoop().comando(0).declaracaoVariavelLocal();
        return builder.visitExpressao(local.expressao());
    }

    private String literal(Expressao e) {
        return assertInstanceOf(Literal.class, e).lexema();
    }

    @Test
    void precedenciaEPosicoes() {
        assertEquals(new Binaria(OpBinaria.SOMA,
                new Literal(CategoriaLiteral.INTEIRO, "2", new Posicao(4, 10)),
                new Binaria(OpBinaria.MULTIPLICACAO,
                        new Literal(CategoriaLiteral.INTEIRO, "3", new Posicao(4, 12)),
                        new Literal(CategoriaLiteral.INTEIRO, "4", new Posicao(4, 14)),
                        new Posicao(4, 13)), new Posicao(4, 11)), expr("2+3*4"));
        var produto = (Binaria) expr("(2+3)*4");
        assertEquals(OpBinaria.MULTIPLICACAO, produto.operador());
        assertEquals(OpBinaria.SOMA, ((Binaria) produto.esquerda()).operador());
    }

    @Test
    void associatividadeESemSimplificacao() {
        var raiz = (Binaria) expr("20-5-3");
        var inicio = (Binaria) raiz.esquerda();
        assertEquals(OpBinaria.SUBTRACAO, inicio.operador());
        assertEquals("20", literal(inicio.esquerda()));
        assertEquals("5", literal(inicio.direita()));
        assertEquals("3", literal(raiz.direita()));
        assertInstanceOf(Unaria.class, ((Binaria) expr("-2*3")).esquerda());
        assertEquals("128", literal(((Unaria) expr("-128")).operando()));
        assertEquals("0", literal(((Binaria) expr("x+0")).direita()));
    }

    @Test
    void logicaEComparacoes() {
        var nao = (Unaria) expr("agh_burz agh_burz ash");
        assertEquals(OpUnaria.NAO, ((Unaria) nao.operando()).operador());
        var e = (Binaria) expr("a < 3 agh b != 0");
        assertEquals(OpBinaria.E, e.operador());
        assertEquals(OpBinaria.MENOR, ((Binaria) e.esquerda()).operador());
        assertEquals(OpBinaria.DIFERENTE, ((Binaria) e.direita()).operador());
        assertEquals(OpBinaria.OU, ((Binaria) expr("a agh_ash b agh c")).operador());
    }

    @Test
    void chamadasListasEIndicesPreservamOrdem() {
        assertTrue(((Chamada) expr("f()")).argumentos().isEmpty());
        var f = (Chamada) expr("f(1, 2+3)");
        assertEquals("f", f.nome());
        assertEquals("1", literal(f.argumentos().getFirst()));
        assertEquals(OpBinaria.SOMA, ((Binaria) f.argumentos().getLast()).operador());
        var v = (Indice) expr("v[i]");
        assertEquals("v", ((Nome) v.base()).nome());
        assertEquals("i", ((Nome) v.indice()).nome());
        assertInstanceOf(Indice.class, ((Indice) expr("v[i][j]")).base());
        assertEquals("1.2e3", literal(((Lista) expr("[1, 1.2e3]")).elementos().getLast()));
        assertEquals("\"a\\nb\"", literal(expr("\"a\\nb\"")));
    }

    @Test
    void larguraDuracaoBitsELeituras() {
        assertEquals(new Duracao("1", "2", new Posicao(4, 10)), expr("nazgum(1, 2)"));
        assertEquals(Optional.of("16"), ((Conversao) expr("ashuk<16>(x)")).destino().largura());
        assertTrue(((Conversao) expr("ashuk(x)")).destino().largura().isEmpty());
        var bits = (OperacaoBits) expr("aghuk<8>(a, 0b1111)");
        assertEquals(OpBits.E, bits.operador());
        assertEquals("8", bits.largura());
        assertEquals("0b1111", literal(bits.operandos().getLast()));
        assertEquals(OpBits.NAO, ((OperacaoBits) expr("burzuk<8>(x)")).operador());
        assertEquals("sensor", ((LeituraAnalogica) expr("gimb_ashum sensor")).recurso().nome());
        assertInstanceOf(LeituraDigital.class, expr("gimb_burzash botao"));
        assertInstanceOf(LeituraSerial.class, expr("gimbatul"));
        assertInstanceOf(Relogio.class, expr("gimb_nazgum"));
    }
}
