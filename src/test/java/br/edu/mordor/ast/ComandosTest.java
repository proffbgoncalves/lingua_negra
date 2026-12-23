package br.edu.mordor.ast;

import br.edu.mordor.ast.Ast.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ComandosTest {
    private final Posicao p = new Posicao(4, 2);
    private final Expressao valor = new Literal(CategoriaLiteral.INTEIRO, "1", p);
    private final Referencia destino = new Nome("i", p);
    private final Bloco vazio = new Bloco(List.of(), p);
    private final VariavelLocal inicial = new VariavelLocal(
            new TipoBase("ashuk", Optional.empty(), p), "i", valor, p);
    private final Atribuicao passo = new Atribuicao(destino, valor, p);

    @Test
    void blocoMantemDeclaracoesEComandosNaOrdemDaFonte() {
        var lista = new ArrayList<Comando>(List.of(inicial, passo, new Continuar(p)));
        var bloco = new Bloco(lista, p);
        lista.clear();
        assertEquals(List.of(inicial, passo, new Continuar(p)), bloco.comandos());
        assertThrows(UnsupportedOperationException.class, () -> bloco.comandos().clear());
    }

    @Test
    void paraPreservaAsOitoCombinacoesDeCamposOpcionais() {
        for (int mascara = 0; mascara < 8; mascara++) {
            var para = new Para((mascara & 1) != 0 ? Optional.of(inicial) : Optional.empty(),
                    (mascara & 2) != 0 ? Optional.of(valor) : Optional.empty(),
                    (mascara & 4) != 0 ? Optional.of(passo) : Optional.empty(), vazio, p);
            assertEquals((mascara & 1) != 0, para.inicio().isPresent());
            assertEquals((mascara & 2) != 0, para.condicao().isPresent());
            assertEquals((mascara & 4) != 0, para.atualizacao().isPresent());
        }
    }

    @Test
    void cabecalhoAceitaChamadaMasNaoDeclaracaoNaAtualizacao() {
        var acao = new ChamadaComando(new Chamada("avancar", List.of(), p), p);
        var para = new Para(Optional.of(acao), Optional.empty(), Optional.of(acao), vazio, p);
        assertSame(acao, para.atualizacao().orElseThrow());
        assertThrows(IllegalArgumentException.class, () ->
                new Para(Optional.empty(), Optional.empty(), Optional.of(inicial), vazio, p));
        assertThrows(IllegalArgumentException.class, () ->
                new Para(Optional.of(new Interromper(p)), Optional.empty(), Optional.empty(), vazio, p));
    }

    @Test
    void guardaCorpoECondicaoDoFacaEnquantoEmLacosAninhados() {
        var parar = new Interromper(new Posicao(6, 8));
        var corpo = new Bloco(List.of(parar), p);
        var interno = new FacaEnquanto(corpo, valor, p);
        var externo = new Enquanto(valor, new Bloco(List.of(interno), p), p);
        assertSame(interno, externo.corpo().comandos().getFirst());
        assertSame(valor, interno.condicao());
        assertEquals(new Posicao(6, 8), interno.corpo().comandos().getFirst().posicao());
        assertSame(corpo, new Repetir(valor, corpo, p).corpo());
    }

    @Test
    void selecaoPreservaOrdemDosCasosEExigePeloMenosUm() {
        var primeiro = new Caso(valor, vazio, p);
        var segundo = new Caso(valor, vazio, new Posicao(8, 2));
        var casos = new ArrayList<>(List.of(primeiro, segundo));
        var selecao = new Selecao(valor, casos, Optional.of(vazio), p);
        casos.clear();
        assertEquals(List.of(primeiro, segundo), selecao.casos());
        assertSame(vazio, selecao.padrao().orElseThrow());
        assertThrows(IllegalArgumentException.class, () ->
                new Selecao(valor, List.of(), Optional.empty(), p));
    }

    @Test
    void distingueVinculoUlAlternativaERetornoComOuSemValor() {
        var comValor = new Retorno(Optional.of(valor), p);
        var semValor = new Retorno(Optional.empty(), p);
        var se = new Se(valor, Optional.of("byteLido"), new Bloco(List.of(comValor), p),
                Optional.of(new Bloco(List.of(semValor), p)), p);
        assertEquals("byteLido", se.vinculoUl().orElseThrow());
        assertSame(comValor, se.entao().comandos().getFirst());
        assertSame(semValor, se.senao().orElseThrow().comandos().getFirst());
        assertNotEquals(comValor, semValor);
    }

    @Test
    void preservaFormatoSerialEOrdemDosOperandosDeSaida() {
        for (var formato : FormatoSerial.values()) {
            assertEquals(formato, new Impressao(formato, valor, p).formato());
        }
        assertSame(destino, new EscritaDigital(valor, destino, p).recurso());
        assertSame(valor, new EscritaPwm(destino, valor, p).valor());
        assertEquals("9600", new IniciarSerial("9600", p).taxa());
        assertSame(valor, new Espera(valor, p).duracao());
    }
}
