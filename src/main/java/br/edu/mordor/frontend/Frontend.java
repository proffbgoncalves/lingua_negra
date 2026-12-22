package br.edu.mordor.frontend;

import br.edu.mordor.MordorLexer;
import br.edu.mordor.MordorParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.antlr.v4.runtime.*;

public final class Frontend {
    public record Inspecao(ResultadoAnalise resultado,
            List<Token> tokens, MordorParser parser) {}

    public ResultadoAnalise analisar(Path caminho) throws IOException {
        return inspecionar(caminho).resultado();
    }

    public ResultadoAnalise analisarTexto(String texto) {
        return processar(texto, "<texto>").resultado();
    }

    public Inspecao inspecionar(Path caminho) throws IOException {
        return processar(Files.readString(caminho, StandardCharsets.UTF_8),
                caminho.toString());
    }

    private Inspecao processar(String texto, String arquivo) {
        var lexico = new ColetorErros(arquivo, "léxica");
        var sintaxe = new ColetorErros(arquivo, "sintática");
        var lexer = new MordorLexer(CharStreams.fromString(texto, arquivo));
        lexer.removeErrorListeners();
        lexer.addErrorListener(lexico);
        var fluxo = new CommonTokenStream(lexer);
        fluxo.fill();
        fluxo.seek(0);
        var parser = new MordorParser(fluxo);
        parser.removeErrorListeners();
        parser.addErrorListener(sintaxe);
        var arvore = parser.programa();
        var resultado = new ResultadoAnalise(arvore,
                lexico.erros(), sintaxe.erros());
        return new Inspecao(resultado, List.copyOf(fluxo.getTokens()), parser);
    }
}
