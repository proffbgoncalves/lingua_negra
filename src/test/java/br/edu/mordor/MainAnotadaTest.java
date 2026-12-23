package br.edu.mordor;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class MainAnotadaTest {
    // Linhas da saída de exemplos/etapa5.mrd, uma ou mais para cada tipo de anotação.
    @ParameterizedTest
    @ValueSource(strings = {
        "inicial: Literal @3:29 categoria=NIVEL lexema=búrz | tipo=NIVEL constante=búrz",
        "globais[0]: ConstanteGlobal @6:0 nome=limite | tipo=ashuk<8> constante=5",
        "inicial: Lista @7:21 | tipo=[ashuk<8>; 3] constante=[10,20,30]",
        "condicao: Binaria @10:11 operador=MAIOR | tipo=LOGICO ordem=10:9,10:13",
        "casos[0]: Caso @22:12 | destino=fim:Selecao@21:8",
        "comandos[0]: Continuar @23:16 | destino=atualizacao:Para@20:4",
        "comandos[0]: Interromper @26:16 | destino=fim:Para@20:4",
        "comandos[1]: Atribuicao @29:8 | ordem=29:16,29:21",
        "valor: Chamada @29:21 nome=maior | tipo=ashuk<8> declaração=9:0 ordem=29:27,29:39",
        "argumentos[1]: Nome @29:39 nome=limite | tipo=ashuk<8> constante=5 declaração=6:0",
        "direita: Conversao @30:24 | tipo=ashum<32> conversão=ashuk<8>->ashum<32>",
        "condicao: Binaria @32:19 operador=E | tipo=LOGICO ordem=32:15,32:29 dispensa-direito-se=burzum",
        "duracao: Duracao @34:25 numerador=1 denominador=2 | tipo=DURACAO constante=500ms"
    })
    void mostraAnotacao(String linha) {
        var r = MainVerificarTest.executar("--anotada", "exemplos/etapa5.mrd");
        assertEquals(0, r.codigo(), r.erros());
        assertEquals("", r.erros());
        assertTrue(r.saida().lines().map(String::strip).toList().contains(linha), r.saida());
    }

    @Test
    void acrescentaAnotacoesSemMudarAArvore() {
        var ast = MainVerificarTest.executar("--ast", "exemplos/etapa5.mrd").saida().lines().toList();
        List<String> semAnotacoes = MainVerificarTest.executar("--anotada", "exemplos/etapa5.mrd")
                .saida().lines().map(l -> l.split(" \\| ")[0]).toList();
        assertEquals(ast, semAnotacoes);
    }

    @ParameterizedTest
    @CsvSource({
        "enunciado/lexicos/01-binario, [léxica]",
        "enunciado/sintaticos/01-declaracao, [sintática]",
        "semantica/invalidos/01-nome-nao-declarado, [semântica]"
    })
    void naoMostraArvoreDeProgramaComErro(String exemplo, String fase) {
        var r = MainVerificarTest.executar("--anotada", "src/test/resources/" + exemplo + ".mrd");
        assertEquals(1, r.codigo());
        assertEquals("", r.saida());
        assertTrue(r.erros().contains(fase), r.erros());
    }
}
