package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.Programa;
import java.util.List;
import java.util.function.Consumer;

/** Executa os verificadores em ordem sobre a mesma AST e para na primeira fase com erros. */
public final class AnaliseSemantica {
    // Cada verificador depende das anotações deixadas pelos anteriores.
    private static final List<Consumer<Analise>> VERIFICADORES = List.of(
            VerificadorTipos::verificar,
            VerificadorRecursos::verificar,
            VerificadorComandos::verificar,
            VerificadorLacos::verificar);

    private AnaliseSemantica() {}

    public static Analise analisar(String arquivo, Programa programa) {
        var analise = ResolucaoNomes.resolver(arquivo, programa);
        for (var verificador : VERIFICADORES) {
            if (!analise.sucesso()) break;
            verificador.accept(analise);
        }
        analise.concluida = analise.sucesso();
        return analise;
    }
}
