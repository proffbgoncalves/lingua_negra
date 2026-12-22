package br.edu.mordor.frontend;

import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.*;

public final class ColetorErros extends BaseErrorListener {
    private final String arquivo;
    private final String fase;
    private final List<String> erros = new ArrayList<>();

    public ColetorErros(String arquivo, String fase) {
        this.arquivo = arquivo;
        this.fase = fase;
    }

    @Override
    public void syntaxError(Recognizer<?, ?> origem, Object simbolo,
            int linha, int coluna, String mensagem, RecognitionException causa) {
        erros.add("%s:%d:%d [%s] %s".formatted(
                arquivo, linha, coluna, fase, mensagem));
    }

    public List<String> erros() {
        return List.copyOf(erros);
    }
}