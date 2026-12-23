package br.edu.mordor.ast;

import br.edu.mordor.ast.Ast.No;
import br.edu.mordor.ast.Ast.Posicao;
import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class ImpressoraAst {
    private ImpressoraAst() {}

    public static String formatar(No raiz) {
        return formatar(raiz, no -> "");
    }

    /** Acrescenta o texto de {@code detalhes} ao fim da linha de cada nó. */
    public static String formatar(No raiz, Function<No, String> detalhes) {
        var saida = new StringBuilder();
        imprimir(saida, raiz, "", "", detalhes);
        return saida.toString();
    }

    // A ordem dos componentes dos records mantém a ordem dos filhos na saída.
    private static void imprimir(StringBuilder saida, No no, String margem, String papel,
            Function<No, String> detalhes) {
        var classe = no.getClass();
        saida.append(margem).append(papel).append(classe.getSimpleName())
                .append(" @").append(no.posicao().linha()).append(':').append(no.posicao().coluna());
        var campos = classe.getRecordComponents();
        var filhos = new java.util.LinkedHashMap<String, No>();
        for (var campo : campos) {
            Object valor = ler(campo, no);
            if (valor instanceof Optional<?> opcional) valor = opcional.orElse(null);
            if (valor == null || valor instanceof Posicao) continue;
            String nome = campo.getName();
            if (valor instanceof No filho) {
                filhos.put(nome, filho);
            } else if (valor instanceof List<?> lista) {
                for (int i = 0; i < lista.size(); i++) {
                    filhos.put(nome + "[" + i + "]", (No) lista.get(i));
                }
            } else {
                saida.append(' ').append(nome).append('=').append(valor);
            }
        }
        saida.append(detalhes.apply(no)).append('\n');
        filhos.forEach((nome, filho) -> imprimir(saida, filho, margem + "  ", nome + ": ", detalhes));
    }

    private static Object ler(RecordComponent campo, No no) {
        try {
            return campo.getAccessor().invoke(no);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Falha ao ler " + campo.getName(), e);
        }
    }
}
