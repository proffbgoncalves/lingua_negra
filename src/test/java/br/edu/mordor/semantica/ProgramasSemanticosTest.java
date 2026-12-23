package br.edu.mordor.semantica;

import br.edu.mordor.ast.AstBuilder;
import br.edu.mordor.frontend.Frontend;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** Programas completos em src/test/resources/semantica, analisados por todos os verificadores. */
class ProgramasSemanticosTest {
    private static Analise analisar(String pasta, String nome) throws IOException {
        var arquivo = Path.of("src/test/resources/semantica", pasta, nome + ".mrd");
        var r = new Frontend().analisar(arquivo);
        // O erro precisa ser semântico, e não léxico ou sintático.
        assertEquals(List.of(), r.errosLexicos());
        assertEquals(List.of(), r.errosSintaticos());
        return AnaliseSemantica.analisar(arquivo.toString(), new AstBuilder().visitPrograma(r.arvore()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "01-nomes-e-escopos", "02-tipos-e-conversoes", "03-recursos-e-serial",
        "04-rotinas", "05-lacos-e-vetores", "06-instantes"
    })
    void aceita(String nome) throws IOException {
        assertEquals(List.of(), analisar("validos", nome).erros());
    }

    @ParameterizedTest
    @CsvSource({
        "01-nome-nao-declarado,      6:20, N-NOME",
        "02-nome-repetido,           7:8,  N-DUP",
        "03-nome-fora-do-escopo,     6:19, N-NOME",
        "04-tipos-diferentes,        7:19, T-TIPO",
        "05-fora-da-faixa,           5:21, I-RANGE",
        "06-divisao-por-zero,        6:25, I-ZERO",
        "07-duracao-fracionada,      5:21, T-RANGE",
        "08-argumentos-a-menos,      8:22, C-ARG",
        "09-argumento-de-outro-tipo, 8:28, C-TIPO",
        "10-caminho-sem-retorno,     3:0,  C-CAMINHO",
        "11-recursao-indireta,       7:10, C-RECURSAO",
        "12-pino-repetido,           4:23, P-DUP",
        "13-pino-sem-pwm,            3:26, P-PWM",
        "14-escrita-em-entrada,      7:36, P-CAP",
        "15-serial-nao-iniciada,     5:4,  S-INICIO",
        "16-escrita-em-constante,    6:4,  C-ESCRITA",
        "17-caso-repetido,           8:17, C-DUP",
        "18-condicao-numerica,       6:14, R-COND",
        "19-salto-fora-de-laco,      6:8,  R-SALTO",
        "20-indice-fora-do-vetor,    6:22, V-INDEX",
        "21-lista-incompleta,        3:21, V-LISTA",
        "22-instante-sem-inicio,     3:0,  T-INSTANTE"
    })
    void rejeita(String nome, String posicao, String codigo) throws IOException {
        var erros = analisar("invalidos", nome).erros();
        assertEquals(1, erros.size(), erros.toString());
        var erro = erros.getFirst();
        assertEquals(posicao, erro.posicao().linha() + ":" + erro.posicao().coluna());
        assertEquals(codigo, erro.codigo());
    }
}
