package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import br.edu.mordor.semantica.Analise.Simbolo;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Programa válido com o que a análise semântica descobriu sobre cada nó.
 * Não muda depois de criado e é a entrada prevista para o gerador de código.
 */
public final class ProgramaAnotado {
    /** Ponto de um comando em que a execução continua. */
    public enum Ponto { FIM, CONDICAO, ATUALIZACAO, PROXIMA_REPETICAO }

    public record Destino(Comando comando, Ponto ponto) {}

    public record MudancaTipo(TipoSemantico origem, TipoSemantico destino) {}

    /**
     * @param tipo tipo de expressões, declarações e tipos escritos no programa
     * @param simbolo declaração a que o nó se refere
     * @param constante valor conhecido na compilação
     * @param conversao tipos envolvidos em uma conversão explícita
     * @param ordem expressões a avaliar durante a execução, da primeira para a última
     * @param curtoCircuito valor do lado esquerdo que dispensa a avaliação do direito
     * @param destino para onde vai a execução depois de um salto ou do fim de um caso
     */
    public record Anotacao(Optional<TipoSemantico> tipo, Optional<Simbolo> simbolo,
            Optional<Object> constante, Optional<MudancaTipo> conversao, List<Expressao> ordem,
            Optional<Boolean> curtoCircuito, Optional<Destino> destino) {
        public Anotacao {
            ordem = List.copyOf(ordem);
        }
    }

    private final Programa programa;
    private final Map<No, Anotacao> anotacoes = new IdentityHashMap<>();

    private ProgramaAnotado(Analise a) {
        programa = a.programa();
        var casos = new IdentityHashMap<No, Destino>();
        Percurso.visitar(programa, no -> {
            if (no instanceof Selecao s) {
                // O fim de um caso sai da seleção e nunca entra no caso seguinte.
                s.casos().forEach(c -> casos.put(c, new Destino(s, Ponto.FIM)));
            }
            anotacoes.put(no, anotar(a, no, casos.get(no)));
        });
    }

    /** Exige uma análise feita por AnaliseSemantica e sem erros. */
    public static ProgramaAnotado de(Analise analise) {
        if (!analise.concluida) {
            throw new IllegalStateException("A AST anotada exige uma análise completa e sem erros");
        }
        return new ProgramaAnotado(analise);
    }

    public Programa programa() { return programa; }

    public Anotacao anotacao(No no) {
        var anotacao = anotacoes.get(no);
        if (anotacao == null) throw new IllegalArgumentException("Nó de outra árvore: " + no);
        return anotacao;
    }

    private static Anotacao anotar(Analise a, No no, Destino fimDoCaso) {
        var tipo = Optional.ofNullable(a.tipos.get(no));
        if (no instanceof Expressao && tipo.isEmpty()) {
            throw new IllegalStateException("Expressão sem tipo: " + no);
        }
        var constante = a.constante(no);
        var conversao = no instanceof Conversao c
                ? Optional.of(new MudancaTipo(a.tipo(c.valor()), a.tipo(c))) : Optional.<MudancaTipo>empty();
        // Uma expressão constante já tem valor: nada é avaliado durante a execução.
        var ordem = constante.isPresent() ? List.<Expressao>of() : ordem(no);
        var curto = constante.isPresent() ? Optional.<Boolean>empty() : curtoCircuito(no);
        return new Anotacao(tipo, Optional.ofNullable(a.simbolo(no)), constante, conversao, ordem, curto,
                Optional.ofNullable(fimDoCaso).or(() -> salto(a, no)));
    }

    private static List<Expressao> ordem(No no) {
        return switch (no) {
            case Binaria b -> List.of(b.esquerda(), b.direita());
            case Chamada c -> c.argumentos();
            case Lista l -> l.elementos();
            case OperacaoBits b -> b.operandos();
            case Indice i -> List.of(i.base(), i.indice());
            // O índice é avaliado antes do valor, e a escrita acontece por último.
            case Atribuicao c -> c.destino() instanceof Indice i
                    ? List.of(i.indice(), c.valor()) : List.of(c.valor());
            default -> List.of();
        };
    }

    private static Optional<Boolean> curtoCircuito(No no) {
        if (!(no instanceof Binaria b)) return Optional.empty();
        return switch (b.operador()) {
            case E -> Optional.of(false);
            case OU -> Optional.of(true);
            default -> Optional.empty();
        };
    }

    private static Optional<Destino> salto(Analise a, No no) {
        return switch (no) {
            case Interromper c -> a.destino(c).map(laco -> new Destino(laco, Ponto.FIM));
            case Continuar c -> a.destino(c).map(laco -> new Destino(laco, continuacao(laco)));
            default -> Optional.empty();
        };
    }

    private static Ponto continuacao(Comando laco) {
        return switch (laco) {
            case Enquanto l -> Ponto.CONDICAO;
            case FacaEnquanto l -> Ponto.CONDICAO;
            case Para l -> Ponto.ATUALIZACAO;
            case Repetir l -> Ponto.PROXIMA_REPETICAO;
            default -> throw new IllegalStateException("Não é um laço: " + laco);
        };
    }
}
