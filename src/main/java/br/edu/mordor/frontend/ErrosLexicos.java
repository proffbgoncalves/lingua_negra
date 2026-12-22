package br.edu.mordor.frontend;

import java.util.Optional;

import org.antlr.v4.runtime.Token;

import br.edu.mordor.MordorLexer;

/** Traduz os tokens inválidos da gramática em mensagens de erro léxico. */
public final class ErrosLexicos {

    private ErrosLexicos() {
    }

    /** Devolve a mensagem de erro, ou vazio se o token for válido. */
    public static Optional<String> mensagem(Token token) {
        return switch (token.getType()) {
            case MordorLexer.NUMERO_INVALIDO -> Optional.of("numeral inválido: " + token.getText());
            case MordorLexer.ESCAPE_INVALIDO -> Optional.of("escape inválido na string: " + token.getText());
            case MordorLexer.STRING_ABERTA -> Optional.of("string sem fechamento: " + token.getText());
            case MordorLexer.COMENTARIO_ABERTO -> Optional.of("comentário sem fechamento");
            default -> Optional.empty();
        };
    }
}
