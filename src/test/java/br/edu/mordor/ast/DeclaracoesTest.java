package br.edu.mordor.ast;

import br.edu.mordor.ast.Ast.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DeclaracoesTest {
    private final Posicao p = new Posicao(1, 0);
    private final TipoBase tipo = new TipoBase("ashuk", Optional.of("16"), p);
    private final Expressao valor = new Literal(CategoriaLiteral.INTEIRO, "1", p);
    private final Bloco vazio = new Bloco(List.of(), p);

    @Test
    void programaMinimoGuardaAmbosOsBlocos() {
        var loop = new Bloco(List.of(), new Posicao(3, 0));
        var programa = new Programa(List.of(), List.of(), List.of(), vazio, loop, p);
        assertSame(vazio, programa.setup());
        assertSame(loop, programa.loop());
        assertEquals(p, programa.posicao());
    }

    @Test
    void preservaOrdemDosRecursosELexemaDoPino() {
        var led = new Recurso(Capacidade.SAIDA_DIGITAL, "led",
                new Pino(BancoPino.DIGITAL, "0x0D", p), Optional.of(valor), p);
        var sensor = new Recurso(Capacidade.ENTRADA_ANALOGICA, "sensor",
                new Pino(BancoPino.ANALOGICO, "0", p), Optional.empty(), p);
        var recursos = new ArrayList<>(List.of(led, sensor));
        var programa = new Programa(recursos, List.of(), List.of(), vazio, vazio, p);
        recursos.clear();
        assertEquals(List.of(led, sensor), programa.recursos());
        assertEquals("0x0D", programa.recursos().getFirst().pino().lexema());
        assertTrue(sensor.inicial().isEmpty());
    }

    @Test
    void diferenciaInicializadoresObrigatoriosEOpcionais() {
        var instante = new TipoEspecial(Especial.INSTANTE, p);
        var inicio = new VariavelGlobal(instante, "inicio", Optional.empty(), p);
        assertTrue(inicio.inicial().isEmpty());
        assertThrows(NullPointerException.class, () -> new VariavelLocal(tipo, "x", null, p));
        assertThrows(NullPointerException.class, () -> new ConstanteGlobal(tipo, "x", null, p));
        assertThrows(NullPointerException.class, () -> new ConstanteLocal(tipo, "x", null, p));
    }

    @Test
    void preservaTiposDeParametrosEListaImutavel() {
        var vetor = new TipoVetor(new TipoBase("ashuk", Optional.empty(), p), "3", p);
        var a = new Parametro(vetor, "dados", p);
        var b = new Parametro(new TipoRecurso(Capacidade.ENTRADA, p), "botao", p);
        var parametros = new ArrayList<>(List.of(a, b));
        var f = new Funcao(tipo, "ler", parametros, vazio, p);
        parametros.clear();
        assertEquals(List.of(a, b), f.parametros());
        assertEquals("16", tipo.largura().orElseThrow());
        assertTrue(new Procedimento("piscar", List.of(), vazio, p).parametros().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> f.parametros().clear());
    }
}
