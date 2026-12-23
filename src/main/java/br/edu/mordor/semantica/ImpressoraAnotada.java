package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import br.edu.mordor.ast.ImpressoraAst;
import br.edu.mordor.semantica.ProgramaAnotado.Anotacao;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/** Mostra a AST com as anotações de cada nó depois de uma barra. */
public final class ImpressoraAnotada {
    private ImpressoraAnotada() {}

    public static String formatar(ProgramaAnotado p) {
        return ImpressoraAst.formatar(p.programa(), no -> detalhes(no, p.anotacao(no)));
    }

    private static String detalhes(No no, Anotacao a) {
        var saida = new StringJoiner(" ", " | ", "").setEmptyValue("");
        a.tipo().ifPresent(t -> saida.add("tipo=" + t));
        a.constante().ifPresent(v -> saida.add("constante=" + valor(v, a.tipo().orElse(TipoSemantico.ERRO))));
        // Na própria declaração, o símbolo só repetiria o que a linha já mostra.
        a.simbolo().filter(s -> s.origem() != no)
                .ifPresent(s -> saida.add("declaração=" + posicao(s.origem())));
        a.conversao().ifPresent(c -> saida.add("conversão=" + c.origem() + "->" + c.destino()));
        if (a.ordem().size() > 1) {
            saida.add("ordem=" + a.ordem().stream().map(ImpressoraAnotada::posicao)
                    .collect(Collectors.joining(",")));
        }
        a.curtoCircuito().ifPresent(v -> saida.add("dispensa-direito-se=" + logico(v)));
        a.destino().ifPresent(d -> saida.add("destino=" + d.ponto().name().toLowerCase(Locale.ROOT)
                + ":" + d.comando().getClass().getSimpleName() + "@" + posicao(d.comando())));
        return saida.toString();
    }

    private static String posicao(No no) {
        return no.posicao().linha() + ":" + no.posicao().coluna();
    }

    private static String logico(boolean valor) { return valor ? "ash" : "burzum"; }

    // Os valores aparecem como seriam escritos em Mordor. A duração aparece em milissegundos.
    private static String valor(Object valor, TipoSemantico tipo) {
        if (valor instanceof List<?> itens) {
            return itens.stream().map(v -> valor(v, tipo.elemento())).collect(Collectors.joining(",", "[", "]"));
        }
        return switch (tipo.base()) {
            case LOGICO -> logico((Boolean) valor);
            case NIVEL -> (Boolean) valor ? "burz_ash" : "búrz";
            case DURACAO -> valor + "ms";
            default -> valor.toString();
        };
    }
}
