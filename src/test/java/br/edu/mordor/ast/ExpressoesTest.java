package br.edu.mordor.ast;

import br.edu.mordor.ast.Ast.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExpressoesTest {
    private final Posicao p = new Posicao(1, 0);
    private final Nome x = new Nome("x", p);
    private final Literal um = new Literal(CategoriaLiteral.INTEIRO, "1", p);

    @Test
    void posicaoSegueLinhaEColunaDoAntlr() {
        assertEquals(p, x.posicao());
        assertThrows(IllegalArgumentException.class, () -> new Posicao(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Posicao(1, -1));
        assertThrows(NullPointerException.class, () -> new Relogio(null));
    }

    @Test
    void preservaGrafiaSemConverterValores() {
        assertEquals("0xFF", new Literal(CategoriaLiteral.INTEIRO, "0xFF", p).lexema());
        assertEquals("1.25e2", new Literal(CategoriaLiteral.FLUTUANTE, "1.25e2", p).lexema());
        var tempo = new Duracao("0b10", "1000", p);
        assertEquals("0b10", tempo.numerador());
        assertEquals("1000", tempo.denominador());
    }

    @Test
    void representaSomaComProdutoNoOperandoDireito() {
        var dois = new Literal(CategoriaLiteral.INTEIRO, "2", new Posicao(1, 4));
        var tres = new Literal(CategoriaLiteral.INTEIRO, "3", new Posicao(1, 8));
        var produto = new Binaria(OpBinaria.MULTIPLICACAO, dois, tres, new Posicao(1, 6));
        var soma = new Binaria(OpBinaria.SOMA, um, produto, new Posicao(1, 2));
        assertEquals(um, soma.esquerda());
        assertEquals(produto, soma.direita());
        assertEquals(6, soma.direita().posicao().coluna());
    }

    @Test
    void protegeListaEArgumentosNaOrdemOriginal() {
        var origem = new ArrayList<Expressao>(List.of(x, um));
        var lista = new Lista(origem, p);
        var chamada = new Chamada("somar", origem, p);
        origem.clear();
        assertEquals(List.of(x, um), lista.elementos());
        assertEquals(lista.elementos(), chamada.argumentos());
        assertThrows(UnsupportedOperationException.class, () -> chamada.argumentos().clear());
        assertThrows(UnsupportedOperationException.class, () -> lista.elementos().clear());
        assertThrows(IllegalArgumentException.class, () -> new Lista(List.of(), p));
        assertTrue(new Chamada("ler", List.of(), p).argumentos().isEmpty());
    }

    @Test
    void destinoIndexadoEConversaoComLarguraOpcional() {
        var alvo = new Indice(x, um, p);
        for (var largura : List.of(Optional.<String>empty(), Optional.of("16"))) {
            var tipo = new TipoBase("ashuk", largura, p);
            var conversao = new Conversao(tipo, um, p);
            var escrita = new Atribuicao(alvo, conversao, p);
            assertEquals(largura, conversao.destino().largura());
            assertEquals(alvo, escrita.destino());
        }
    }

    @Test
    void distingueLogicaDeBitsEValidaQuantidadeDeOperandos() {
        var negacao = new Unaria(OpUnaria.NAO, x, p);
        var conjuncao = new Binaria(OpBinaria.E, x, negacao, p);
        assertEquals(negacao, conjuncao.direita());
        for (OpBits op : OpBits.values()) {
            var args = op == OpBits.NAO ? List.<Expressao>of(x) : List.<Expressao>of(x, um);
            var bits = new OperacaoBits(op, "16", args, p);
            assertEquals("16", bits.largura());
            assertThrows(UnsupportedOperationException.class, () -> bits.operandos().clear());
        }
        assertThrows(IllegalArgumentException.class, () -> new OperacaoBits(OpBits.E, "8", List.of(x), p));
        assertThrows(IllegalArgumentException.class, () -> new OperacaoBits(OpBits.NAO, "8", List.of(x, um), p));
    }

    @Test
    void distingueLeiturasEConservaPosicaoDoRecurso() {
        var sensor = new Nome("sensor", new Posicao(4, 17));
        assertEquals(sensor, new LeituraAnalogica(sensor, p).recurso());
        assertEquals(17, new LeituraDigital(sensor, p).recurso().posicao().coluna());
        assertNotEquals(new LeituraSerial(p), new Relogio(p));
    }
}
