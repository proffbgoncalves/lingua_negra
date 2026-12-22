package br.edu.mordor.frontend;

import br.edu.mordor.MordorParser;
import java.util.List;

public record ResultadoAnalise(MordorParser.ProgramaContext arvore,
        List<String> errosLexicos, List<String> errosSintaticos) {
    public ResultadoAnalise {
        errosLexicos = List.copyOf(errosLexicos);
        errosSintaticos = List.copyOf(errosSintaticos);
    }

    public boolean sucesso() {
        return errosLexicos.isEmpty() && errosSintaticos.isEmpty();
    }
}
