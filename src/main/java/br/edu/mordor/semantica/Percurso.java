package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.No;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Visita apenas os nós da AST, na ordem dos campos de cada record. */
final class Percurso {
    private Percurso() {}

    static void visitar(No raiz, Consumer<No> acao) {
        acao.accept(raiz);
        filhos(raiz, filho -> visitar(filho, acao));
    }

    static void filhos(No no, Consumer<No> acao) {
        for (var campo : no.getClass().getRecordComponents()) {
            try {
                Object item = campo.getAccessor().invoke(no);
                if (item instanceof Optional<?> opcional) item = opcional.orElse(null);
                if (item instanceof No filho) acao.accept(filho);
                if (item instanceof List<?> lista) {
                    for (var valor : lista) if (valor instanceof No filho) acao.accept(filho);
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Campo inacessível: " + campo.getName(), e);
            }
        }
    }
}
