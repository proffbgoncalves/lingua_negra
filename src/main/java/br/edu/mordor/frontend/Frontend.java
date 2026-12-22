package br.edu.mordor.frontend;

import br.edu.mordor.MordorLexer;
import br.edu.mordor.MordorParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import java.util.Optional;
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

    // O lexer reconhece as palavras reservadas em NFC e NFD na fonte original.
    // Normalizar apenas o texto do ID preserva as strings e as posições dos tokens.
    private static void normalizarIdentificador(Token token) {
        if (token.getType() != MordorLexer.ID) return;
        String original = token.getText();
        String nome = Normalizer.normalize(original, Normalizer.Form.NFC);
        if (!nome.equals(original)) {
            ((WritableToken) token).setText(nome);
        }
    }

    private Inspecao processar(String texto, String arquivo) {
        ColetorErros errosLexicos = new ColetorErros(arquivo, "léxica");
        ColetorErros errosSintaticos = new ColetorErros(arquivo, "sintática");

        // 1. Lexer: transforma os caracteres em tokens.
        CharStream input = CharStreams.fromString(texto, arquivo);
        MordorLexer lexer = new MordorLexer(input);
        lexer.removeErrorListeners();
        lexer.addErrorListener(errosLexicos);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        tokens.fill();

        // 2. Tokens inválidos (0b102, "abc sem fim...) também são erros léxicos.
        for (Token token : tokens.getTokens()) {
            normalizarIdentificador(token);
            Optional<String> mensagem = ErrosLexicos.mensagem(token);
            if (mensagem.isPresent()) {
                errosLexicos.syntaxError(lexer, token, token.getLine(),
                        token.getCharPositionInLine(), mensagem.get(), null);
            }
        }

        // 3. Parser: monta a árvore a partir dos tokens.
        MordorParser parser = new MordorParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(errosSintaticos);
        MordorParser.ProgramaContext arvore = parser.programa();

        // 4. Com erro léxico, os erros do parser são só consequência dele.
        List<String> sintaticos = errosSintaticos.erros();
        if (!errosLexicos.erros().isEmpty()) {
            sintaticos = List.of();
        }

        ResultadoAnalise resultado =
                new ResultadoAnalise(arvore, errosLexicos.erros(), sintaticos);
        return new Inspecao(resultado, List.copyOf(tokens.getTokens()), parser);
    }
}
