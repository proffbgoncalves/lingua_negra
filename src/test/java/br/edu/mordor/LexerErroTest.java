package br.edu.mordor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.mordor.frontend.Frontend;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Entradas com erro léxico: confere a fase, a posição e a mensagem (seções 23.1 e 26.1). */
class LexerErroTest {

    /** O número começa na coluna 14 da linha 2, depois de "ashuk valor = ". */
    @ParameterizedTest
    @ValueSource(strings = {
        "0b102", "0xFG", "0x", "007", "1.2.3",           // tabela da seção 26.1
        "1e", "0XFF", "1_000", "01.5", "5.", "1.5f"      // seções 5.2 e 6.1.1
    })
    void rejeitaONumeralInteiro(String numeral) {
        confere("ashuk valor = " + numeral + ";", "2:14", "numeral inválido: " + numeral);
    }

    @Test
    void rejeitaIdentificadorIniciadoPorAlgarismo() {
        confere("ashuk 2contador = 1;", "2:6", "numeral inválido: 2contador");
    }

    @Test
    void rejeitaStringSemFechamento() {
        confere("thrak thrak_nazg \"Ola;", "2:17", "string sem fechamento: \"Ola;");
    }

    @Test
    void rejeitaEscapeInexistente() {
        confere("thrak thrak_nazg \"Ola\\q\";", "2:17", "escape inválido na string: \"Ola\\q\"");
    }

    @Test
    void rejeitaComentarioSemFechamento() {
        confere("/* comentario sem fim", "2:0", "comentário sem fechamento");
    }

    @Test
    void rejeitaCaractereForaDaLinguagem() {
        confere("ashuk valor = @;", "2:14", "token recognition error at: '@'");
    }

    @Test
    void rejeitaPontoSemAlgarismoAntes() {
        confere("ashum_nazg valor = .5;", "2:19", "token recognition error at: '.'");
    }

    @Test
    void informaTodosOsErrosDoArquivo() {
        var r = new Frontend().analisarTexto("007\n\"abc");
        assertEquals(List.of("<texto>:1:0 [léxica] numeral inválido: 007",
                "<texto>:2:0 [léxica] string sem fechamento: \"abc"), r.errosLexicos());
    }

    /** Coloca o trecho na linha 2 de um programa e espera exatamente um erro, na fase léxica. */
    private static void confere(String trecho, String posicao, String mensagem) {
        var r = new Frontend().analisarTexto(
                "lûg ishi {} ash_durb ishi {} durbatulûk ishi {\n" + trecho + "\n}");
        assertEquals(List.of("<texto>:" + posicao + " [léxica] " + mensagem), r.errosLexicos());
        assertEquals(List.of(), r.errosSintaticos());
    }
}
