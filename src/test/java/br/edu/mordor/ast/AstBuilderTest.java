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

    private Programa programa(String codigo) {
        var r = frontend.analisarTexto(codigo);
        assertTrue(r.sucesso(), () -> r.errosLexicos() + " " + r.errosSintaticos());
        return builder.visitPrograma(r.arvore());
    }

    private Bloco loop(String comandos) {
        return programa("lûg ishi {}\nash_durb ishi {}\ndurbatulûk ishi {\n" + comandos + "\n}").loop();
    }

    private Expressao expr(String texto) {
        return ((VariavelLocal) loop("ashuk y = " + texto + ";").comandos().getFirst()).inicial();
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

    @Test
    void vetorComLarguraEAtribuicaoIndexada() {
        var cmds = loop("[ashuk<16>; 3] v = [1,2,3]; v[1] = 7;").comandos();
        var tipo = (TipoVetor) ((VariavelLocal) cmds.getFirst()).tipo();
        assertEquals("3", tipo.comprimento());
        assertEquals(Optional.of("16"), tipo.elemento().largura());
        var escrita = (Atribuicao) cmds.getLast();
        assertEquals("1", literal(((Indice) escrita.destino()).indice()));
        assertEquals("7", literal(escrita.valor()));
    }

    @Test
    void recursosGlobaisProcedimentoESaidas() {
        var p = programa("""
                lûg ishi { thrakat led = nazg(13): búrz; }
                ashuk x;
                krimp ashuk y = 2;
                durb durb_burz ligar(thrakat alvo) ishi {
                    thrak thrak_burzash burz_ash ul alvo;
                    thrakul;
                }
                ash_durb ishi { ash_nazg 9600; }
                durbatulûk ishi { thrak ligar(led); }
                """);
        assertEquals("13", p.recursos().getFirst().pino().lexema());
        assertTrue(((VariavelGlobal) p.globais().getFirst()).inicial().isEmpty());
        assertEquals("2", literal(((ConstanteGlobal) p.globais().getLast()).valor()));
        var rotina = (Procedimento) p.rotinas().getFirst();
        assertInstanceOf(TipoRecurso.class, rotina.parametros().getFirst().tipo());
        var escrita = (EscritaDigital) rotina.corpo().comandos().getFirst();
        assertEquals("alvo", ((Nome) escrita.recurso()).nome());
        assertTrue(((Retorno) rotina.corpo().comandos().getLast()).valor().isEmpty());
        assertEquals("9600", ((IniciarSerial) p.setup().comandos().getFirst()).taxa());
        assertEquals("ligar", ((ChamadaComando) p.loop().comandos().getFirst()).chamada().nome());
    }

    @Test
    void lacosAninhados() {
        var cmds = loop("""
                durb_gimb ash ishi { durb_ash 2 ishi { krimp_durb; } }
                durb_at ishi { thrak_durb; } durb_gimb burzum;
                """).comandos();
        var enquanto = (Enquanto) cmds.getFirst();
        var repetir = (Repetir) enquanto.corpo().comandos().getFirst();
        assertEquals("2", literal(repetir.contagem()));
        assertInstanceOf(Interromper.class, repetir.corpo().comandos().getFirst());
        var faca = (FacaEnquanto) cmds.getLast();
        assertEquals("burzum", literal(faca.condicao()));
        assertInstanceOf(Continuar.class, faca.corpo().comandos().getFirst());
    }

    @Test
    void cabecalhosOpcionaisDoPara() {
        for (int i = 0; i < 8; i++) {
            String inicio = (i & 1) == 0 ? "" : "ashuk i = 0";
            String condicao = (i & 2) == 0 ? "" : "i < 3";
            String passo = (i & 4) == 0 ? "" : "i = i+1";
            var para = (Para) loop("durb_nazg (" + inicio + ";" + condicao + ";" + passo
                    + ") ishi {}").comandos().getFirst();
            assertEquals(!inicio.isEmpty(), para.inicio().isPresent());
            assertEquals(!condicao.isEmpty(), para.condicao().isPresent());
            assertEquals(!passo.isEmpty(), para.atualizacao().isPresent());
        }
    }

    private String atribuido(Bloco bloco) {
        return literal(((Atribuicao) bloco.comandos().getFirst()).valor());
    }

    @Test
    void ramosEVinculoUl() {
        var cmds = loop("""
                gimb x < 3 ishi { a = 1; } gimb_burz ishi { a = 2; }
                gimb gimbatul ul recebido ishi { thrak thrak_ash recebido; }
                """).comandos();
        var se = (Se) cmds.getFirst();
        assertEquals(OpBinaria.MENOR, ((Binaria) se.condicao()).operador());
        assertEquals("1", atribuido(se.entao()));
        assertEquals("2", atribuido(se.senao().orElseThrow()));
        assertTrue(se.vinculoUl().isEmpty());
        var comNome = (Se) cmds.getLast();
        assertEquals(Optional.of("recebido"), comNome.vinculoUl());
        assertInstanceOf(LeituraSerial.class, comNome.condicao());
        assertTrue(comNome.senao().isEmpty());
        assertEquals("recebido", ((Nome) ((Impressao) comNome.entao().comandos().getFirst()).valor()).nome());
    }

    @Test
    void casosEmOrdemEPadraoOpcional() {
        var cmds = loop("""
                gimbul x ishi {
                    gimb_ash 2 ishi { a = 4; }
                    gimb_ash 1 ishi { a = 5; }
                    gimb_burz ishi { a = 6; }
                }
                gimbul y ishi { gimb_ash 7 ishi {} }
                """).comandos();
        var escolha = (Selecao) cmds.getFirst();
        assertEquals("x", ((Nome) escolha.seletor()).nome());
        assertEquals(List.of("2","1"), escolha.casos().stream().map(c -> literal(c.valor())).toList());
        assertEquals(List.of("4","5"), escolha.casos().stream().map(c -> atribuido(c.corpo())).toList());
        assertEquals("6", atribuido(escolha.padrao().orElseThrow()));
        var simples = (Selecao) cmds.getLast();
        assertEquals(1, simples.casos().size());
        assertTrue(simples.padrao().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sintaxe/01-expressoes", "sintaxe/02-rotinas", "sintaxe/03-decisoes",
            "sintaxe/04-lacos", "sintaxe/05-recursos", "enunciado/media", "enunciado/rotinas", "enunciado/completo"})
    void constroiProgramasAnteriores(String exemplo) throws IOException {
        var partes = exemplo.split("/");
        var arquivo = Path.of("src/test/resources", partes[0], "validos", partes[1] + ".mrd");
        var r = frontend.analisar(arquivo);
        assertTrue(r.sucesso());
        var ast = builder.visitPrograma(r.arvore());
        assertFalse(ast.loop().comandos().isEmpty() && ast.setup().comandos().isEmpty() && ast.rotinas().isEmpty());
        assertTrue(ImpressoraAst.formatar(ast).startsWith("Programa @"));
    }
}
