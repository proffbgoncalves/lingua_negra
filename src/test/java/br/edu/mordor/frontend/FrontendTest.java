package br.edu.mordor.frontend;

import br.edu.mordor.MordorLexer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import org.antlr.v4.runtime.Token;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FrontendTest {
    private final Frontend frontend = new Frontend();
    private static final String MINIMO =
            "lûg ishi {} ash_durb ishi {} durbatulûk ishi {}";

    @Test
    void aceitaMinimo() {
        assertTrue(frontend.analisarTexto(MINIMO).sucesso());
    }

    @Test
    void apontaCaractereInvalido() {
        var r = frontend.analisarTexto("@ " + MINIMO);
        assertFalse(r.sucesso());
        assertTrue(r.errosLexicos().stream()
                .anyMatch(e -> e.contains(":1:0 [léxica]")));
    }

    @Test
    void aceitaMinimoEmNfd() {
        assertTrue(frontend.analisarTexto(Normalizer.normalize(MINIMO, Normalizer.Form.NFD)).sucesso());
    }

    @Test
    void normalizaNomesSemAlterarStringsOuPrefixos(@TempDir Path dir) throws Exception {
        String nfd = Normalizer.normalize("posição", Normalizer.Form.NFD);
        String fonte = "lûg ishi {} ash_durb ishi {} durbatulûk ishi { "
                + "ashuk posição = 1; " + nfd + " = 2; burzash lûgExtra = búrz; "
                + "nazg_ul texto = \"" + nfd + "\"; }";
        Path arquivo = dir.resolve("nomes.mrd");
        Files.writeString(arquivo, Normalizer.normalize(fonte, Normalizer.Form.NFD));
        var dados = frontend.inspecionar(arquivo);
        assertTrue(dados.resultado().sucesso());
        assertEquals(List.of("posição", "posição", "lûgExtra", "texto"), dados.tokens().stream()
                .filter(t -> t.getType() == MordorLexer.ID).map(Token::getText).toList());
        assertTrue(dados.tokens().stream().anyMatch(t -> t.getType() == MordorLexer.LOW));
        assertEquals("\"" + nfd + "\"", dados.tokens().stream()
                .filter(t -> t.getType() == MordorLexer.STRING_LITERAL).findFirst().orElseThrow().getText());
    }

    @Test
    void mantemColunasOriginaisDepoisDeAcentosDecompostos() {
        String nfd = Normalizer.normalize(MINIMO, Normalizer.Form.NFD);
        var r = frontend.analisarTexto(nfd + " @");
        assertTrue(r.errosLexicos().getFirst().contains(":1:" + (nfd.length() + 1) + " [léxica]"));
        String antes = Normalizer.normalize("lûg ishi {} ash_durb ", Normalizer.Form.NFD);
        var incompleto = frontend.analisarTexto(antes + "{} durbatulûk ishi {}");
        assertTrue(incompleto.errosLexicos().isEmpty());
        assertTrue(incompleto.errosSintaticos().getFirst().contains(":1:" + antes.length() + " [sintática]"));
    }

    @Test
    void naoAceitaAliasSemAcentoComoReservada() {
        assertFalse(frontend.analisarTexto(MINIMO.replace("lûg", "lug")).sucesso());
        assertFalse(frontend.analisarTexto(MINIMO.replace("durbatulûk", "durbatuluk")).sucesso());
    }

    @Test
    void exigeFechamentoDoBloco() {
        var r = frontend.analisarTexto(MINIMO.substring(0, MINIMO.length() - 1));
        assertTrue(r.errosLexicos().isEmpty());
        assertFalse(r.errosSintaticos().isEmpty());
    }
}
