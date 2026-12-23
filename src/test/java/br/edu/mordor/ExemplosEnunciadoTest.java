package br.edu.mordor;

import br.edu.mordor.frontend.Frontend;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class ExemplosEnunciadoTest {
    private static final Path BASE = Path.of("src/test/resources/enunciado");
    private final Frontend frontend = new Frontend();

    // Seções 6.1.4, 18.2.3 e 25.1. Confere também as construções centrais de cada exemplo.
    @ParameterizedTest
    @CsvSource({
        "media, declaracaoFuncao comandoReturn chamada",
        "rotinas, declaracaoFuncao declaracaoProcedimento chamada comandoAcao",
        "completo, declaracaoRecurso declaracaoConstante comandoFor comandoContinue comandoSwitch comandoDoWhile comandoWhile comandoBreak comandoRepeat"
    })
    void aceitaAteOFim(String arquivo, String regras) throws IOException {
        var dados = frontend.inspecionar(BASE.resolve("validos").resolve(arquivo + ".mrd"));
        var r = dados.resultado();
        assertTrue(r.sucesso(), () -> r.errosLexicos() + " " + r.errosSintaticos());
        assertNotNull(r.arvore().EOF());
        var arvore = r.arvore().toStringTree(dados.parser());
        for (String regra : regras.split(" ")) {
            assertTrue(arvore.contains("(" + regra + " "), regra);
        }
    }

    @ParameterizedTest
    @CsvSource({
        "01-binario,      4:18, numeral inválido: 0b102",
        "02-hexadecimal,  4:18, numeral inválido: 0xFG",
        "03-prefixo,      4:18, numeral inválido: 0x",
        "04-zero,         4:18, numeral inválido: 007",
        "05-decimal,      4:23, numeral inválido: 1.2.3",
        "06-nome,         4:10, numeral inválido: 2contador",
        "07-string,       4:21, string sem fechamento",
        "08-escape,       4:21, escape inválido",
        "09-comentario,   4:4,  comentário sem fechamento",
        "10-caractere,    4:18, token recognition error"
    })
    void rejeitaNaFaseLexica(String arquivo, String posicao, String mensagem) throws IOException {
        var caminho = BASE.resolve("lexicos").resolve(arquivo + ".mrd");
        var r = frontend.analisar(caminho);
        assertTrue(r.errosSintaticos().isEmpty(), r.errosSintaticos().toString());
        assertEquals(1, r.errosLexicos().size(), r.errosLexicos().toString());
        assertTrue(r.errosLexicos().getFirst().startsWith(
                caminho + ":" + posicao + " [léxica] " + mensagem), r.errosLexicos().toString());
    }

    @ParameterizedTest
    @CsvSource({
        "01-declaracao,    5:0,  missing ';'",
        "02-condicional,   4:13, mismatched input 'thrak'",
        "03-separador,     4:20, missing ';'",
        "04-faca-enquanto, 5:0,  missing ';'",
        "05-interrupcao,   4:32, mismatched input '('",
        "06-operando,      4:22, mismatched input ';'",
        "07-inicializador, 4:15, mismatched input ';'",
        "08-atribuicao,    5:16, mismatched input '='",
        "09-parentese,     4:24, missing ')'",
        "10-sem-setup,     1:12, mismatched input 'durbatulûk'"
    })
    void rejeitaSomenteNoParser(String arquivo, String posicao, String mensagem) throws IOException {
        var caminho = BASE.resolve("sintaticos").resolve(arquivo + ".mrd");
        var r = frontend.analisar(caminho);
        assertTrue(r.errosLexicos().isEmpty(), r.errosLexicos().toString());
        assertFalse(r.errosSintaticos().isEmpty(), arquivo);
        assertTrue(r.errosSintaticos().getFirst().startsWith(
                caminho + ":" + posicao + " [sintática] " + mensagem), r.errosSintaticos().toString());
    }
}
