package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Analise {
    public record Diagnostico(String arquivo, Posicao posicao, String codigo, String descricao) {
        @Override public String toString() {
            return arquivo + ":" + posicao.linha() + ":" + posicao.coluna()
                    + " [semântica] " + codigo + " " + descricao;
        }
    }

    public record Simbolo(String nome, TipoSemantico tipo, No origem, boolean mutavel) {}

    private final String arquivo;
    private final Programa programa;
    private final List<Diagnostico> erros = new ArrayList<>();
    final Map<No, Simbolo> simbolos = new IdentityHashMap<>();
    final Map<No, TipoSemantico> tipos = new IdentityHashMap<>();
    final Map<No, Object> valores = new IdentityHashMap<>();
    final Map<Comando, Comando> destinos = new IdentityHashMap<>();
    // Verdadeiro só depois que todos os verificadores terminam sem erros.
    boolean concluida;

    Analise(String arquivo, Programa programa) {
        this.arquivo = arquivo;
        this.programa = programa;
    }

    public Programa programa() { return programa; }
    public List<Diagnostico> erros() { return List.copyOf(erros); }
    public boolean sucesso() { return erros.isEmpty(); }
    public Simbolo simbolo(No no) { return simbolos.get(no); }
    public TipoSemantico tipo(No no) { return tipos.getOrDefault(no, TipoSemantico.ERRO); }
    public Optional<Object> constante(No no) { return Optional.ofNullable(valores.get(no)); }
    public Optional<Comando> destino(Comando salto) { return Optional.ofNullable(destinos.get(salto)); }

    void erro(No no, String codigo, String descricao) {
        erros.add(new Diagnostico(arquivo, no.posicao(), codigo, descricao));
    }
}
