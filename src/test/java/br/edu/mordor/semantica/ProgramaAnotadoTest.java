package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import br.edu.mordor.ast.AstBuilder;
import br.edu.mordor.frontend.Frontend;
import br.edu.mordor.semantica.ProgramaAnotado.*;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import static br.edu.mordor.semantica.TipoSemantico.*;
import static org.junit.jupiter.api.Assertions.*;

class ProgramaAnotadoTest extends BaseSemanticaTest {
    private static ProgramaAnotado anotar(String fonte) {
        var a = AnaliseSemantica.analisar("teste.mrd", resolver(fonte).programa());
        ok(a);
        return ProgramaAnotado.de(a);
    }

    private static ProgramaAnotado loop(String comandos) {
        return anotar(programa("", "", comandos));
    }

    /** Todos os nós de um tipo, na ordem em que aparecem no programa. */
    private static <T extends No> List<T> nos(ProgramaAnotado p, Class<T> classe) {
        var encontrados = new ArrayList<T>();
        Percurso.visitar(p.programa(), no -> { if (classe.isInstance(no)) encontrados.add(classe.cast(no)); });
        return encontrados;
    }

    @Test void guardaTipoSimboloEConstante() {
        var p = loop("krimp ashuk limite = 2 + 3; ashum<16> x = 1; x = x + 4; ashuk y = limite;");
        var limite = nos(p, ConstanteLocal.class).getFirst();
        assertEquals(Optional.of(BYTE), p.anotacao(limite).tipo());
        assertEquals(Optional.of(BigInteger.valueOf(5)), p.anotacao(limite).constante());

        var nomes = nos(p, Nome.class);
        var usoDeX = p.anotacao(nomes.get(1));
        assertEquals(Optional.of(inteiro(true, 16)), usoDeX.tipo());
        assertSame(nos(p, VariavelLocal.class).getFirst(), usoDeX.simbolo().orElseThrow().origem());
        assertTrue(usoDeX.constante().isEmpty());
        assertEquals(Optional.of(BigInteger.valueOf(5)), p.anotacao(nomes.getLast()).constante());
    }

    @Test void vinculoUlTemSimboloDeByte() {
        var p = anotar(programa("", "ash_nazg 9600;", "gimb gimbatul ul lido ishi { thrak thrak_ash lido; }"));
        var se = nos(p, Se.class).getFirst();
        assertEquals(Optional.of(OPCIONAL), p.anotacao(se.condicao()).tipo());
        var lido = p.anotacao(nos(p, Nome.class).getFirst()).simbolo().orElseThrow();
        assertSame(se, lido.origem());
        assertEquals(BYTE, lido.tipo());
    }

    @Test void registraOsTiposDaConversao() {
        var p = loop("ashum x = 1; ashuk<16> y = ashuk<16>(x);");
        var c = nos(p, Conversao.class).getFirst();
        assertEquals(Optional.of(new MudancaTipo(INT, inteiro(false, 16))), p.anotacao(c).conversao());
        assertTrue(p.anotacao(c.valor()).conversao().isEmpty());
    }

    @Test void avaliaArgumentosDaEsquerdaParaADireita() {
        var p = anotar(programa("durb ashuk f(ashuk a, ashuk b) ishi { thrakul a; }", "",
                "ashuk x = 1; x = f(x + 1, f(x, 2));"));
        var chamada = nos(p, Chamada.class).getFirst();
        assertEquals(2, chamada.argumentos().size());
        assertEquals(chamada.argumentos(), p.anotacao(chamada).ordem());
    }

    @Test void avaliaIndiceAntesDoValorNaEscrita() {
        var p = anotar(programa("[ashuk; 3] v = [1, 2, 3];", "", "ashuk i = 0; v[i + 1] = v[i]; i = i + 1;"));
        var escritas = nos(p, Atribuicao.class);
        var noVetor = escritas.getFirst();
        assertEquals(List.of(((Indice) noVetor.destino()).indice(), noVetor.valor()), p.anotacao(noVetor).ordem());
        assertEquals(List.of(escritas.getLast().valor()), p.anotacao(escritas.getLast()).ordem());
    }

    @Test void expressaoConstanteNaoEAvaliadaDuranteAExecucao() {
        var p = loop("ashum x = 2 + 3; ashburz y = ash agh burzum;");
        for (var b : nos(p, Binaria.class)) {
            assertTrue(p.anotacao(b).constante().isPresent());
            assertEquals(List.of(), p.anotacao(b).ordem());
            assertTrue(p.anotacao(b).curtoCircuito().isEmpty());
        }
    }

    @Test void indicaQuandoOLadoDireitoEDispensado() {
        var p = loop("ashburz a = ash; ashburz b = a agh a; b = a agh_ash a; b = a == a;");
        var curtos = nos(p, Binaria.class).stream().map(b -> p.anotacao(b).curtoCircuito()).toList();
        assertEquals(List.of(Optional.of(false), Optional.of(true), Optional.empty()), curtos);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "durb_gimb ash ishi { SALTO; }                    | CONDICAO",
        "durb_at ishi { SALTO; } durb_gimb ash;           | CONDICAO",
        "durb_nazg (;;) ishi { SALTO; }                   | ATUALIZACAO",
        "durb_ash 2 ishi { SALTO; }                       | PROXIMA_REPETICAO"
    })
    void distingueSairDeContinuar(String laco, Ponto continuacao) {
        var sair = loop(laco.replace("SALTO", "krimp_durb"));
        assertEquals(new Destino(sair.programa().loop().comandos().getFirst(), Ponto.FIM),
                sair.anotacao(nos(sair, Interromper.class).getFirst()).destino().orElseThrow());
        var continuar = loop(laco.replace("SALTO", "thrak_durb"));
        assertEquals(new Destino(continuar.programa().loop().comandos().getFirst(), continuacao),
                continuar.anotacao(nos(continuar, Continuar.class).getFirst()).destino().orElseThrow());
    }

    @Test void saltoDentroDeSelecaoVaiParaOLacoMaisInterno() {
        var p = loop("durb_gimb ash ishi { durb_ash 2 ishi { gimbul 1 ishi { gimb_ash 1 ishi { krimp_durb; } } } }");
        var destino = p.anotacao(nos(p, Interromper.class).getFirst()).destino().orElseThrow();
        assertSame(nos(p, Repetir.class).getFirst(), destino.comando());
    }

    @Test void fimDoCasoSaiDaPropriaSelecao() {
        var p = loop("gimbul 1 ishi { gimb_ash 1 ishi { gimbul 5 ishi { gimb_ash 5 ishi {} } } "
                + "gimb_ash 2 ishi {} gimb_burz ishi {} }");
        var selecoes = nos(p, Selecao.class);
        assertEquals(2, selecoes.size());
        for (var s : selecoes) {
            for (var caso : s.casos()) {
                var destino = p.anotacao(caso).destino().orElseThrow();
                assertSame(s, destino.comando());
                assertEquals(Ponto.FIM, destino.ponto());
            }
        }
    }

    @Test void exigeAnaliseCompletaESemErros() {
        assertThrows(IllegalStateException.class,
                () -> ProgramaAnotado.de(resolver(programa("", "", ""))));
        var comErro = AnaliseSemantica.analisar("teste.mrd", resolver(programa("", "", "krimp_durb;")).programa());
        assertFalse(comErro.sucesso());
        assertThrows(IllegalStateException.class, () -> ProgramaAnotado.de(comErro));
    }

    @Test void recusaNoDeOutraArvoreENaoPermiteAlteracao() {
        var p = loop("ashuk x = 1; x = x + 1;");
        var outra = loop("ashuk x = 1; x = x + 1;");
        assertThrows(IllegalArgumentException.class, () -> p.anotacao(outra.programa()));
        var ordem = p.anotacao(nos(p, Binaria.class).getFirst()).ordem();
        assertThrows(UnsupportedOperationException.class, ordem::clear);
    }

    static Stream<Path> programasValidos() throws IOException {
        var arquivos = new ArrayList<Path>();
        for (var pasta : List.of("exemplos", "src/test/resources/semantica/validos",
                "src/test/resources/enunciado/validos", "src/test/resources/sintaxe/validos")) {
            try (var lista = Files.list(Path.of(pasta))) {
                lista.filter(f -> f.toString().endsWith(".mrd")).sorted().forEach(arquivos::add);
            }
        }
        return arquivos.stream();
    }

    /** Nenhuma expressão, chamada ou salto de um programa válido fica sem anotação. */
    @ParameterizedTest
    @MethodSource("programasValidos")
    void anotaProgramaInteiro(Path arquivo) throws IOException {
        var arvore = new Frontend().analisar(arquivo).arvore();
        var a = AnaliseSemantica.analisar(arquivo.toString(), new AstBuilder().visitPrograma(arvore));
        ok(a);
        var p = ProgramaAnotado.de(a);
        Percurso.visitar(p.programa(), no -> {
            var anotacao = p.anotacao(no);
            if (no instanceof Expressao) assertNotEquals(ERRO, anotacao.tipo().orElseThrow());
            if (no instanceof Nome || no instanceof Chamada) assertTrue(anotacao.simbolo().isPresent());
            if (no instanceof Interromper || no instanceof Continuar || no instanceof Caso) {
                assertTrue(anotacao.destino().isPresent());
            }
        });
    }
}
