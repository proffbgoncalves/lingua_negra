package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import static br.edu.mordor.semantica.TipoSemantico.*;
import java.math.BigInteger;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class VerificadorLacos {
    private final Analise a;
    private final Set<Rotina> ativas = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Rotina> concluidas = Collections.newSetFromMap(new IdentityHashMap<>());

    private VerificadorLacos(Analise a) { this.a = a; }

    public static void verificar(Analise a) {
        var v = new VerificadorLacos(a);
        v.visitar(a.programa(), null);
        v.instantes();
        a.programa().rotinas().forEach(v::rotina);
    }

    private void visitar(No no, Comando destino) {
        switch (no) {
            case Interromper c -> salto(c, destino);
            case Continuar c -> salto(c, destino);
            case Enquanto c -> condicao(c.condicao());
            case FacaEnquanto c -> condicao(c.condicao());
            case Para c -> c.condicao().ifPresent(this::condicao);
            case Repetir c -> {
                var t = a.tipo(c.contagem());
                if (t != ERRO && !t.inteiro()) a.erro(c.contagem(), "R-TIPO", "Contagem deve ser inteira");
                if (a.valores.get(c.contagem()) instanceof BigInteger n && n.signum() < 0) {
                    a.erro(c.contagem(), "R-COUNT", "Contagem negativa");
                }
            }
            case Lista l -> {
                var t = a.tipo(l);
                if (t.vetor() && t.comprimento() != l.elementos().size()) {
                    a.erro(l, "V-LISTA", "Esperados " + t.comprimento() + " elementos");
                }
            }
            case Indice i -> {
                var t = a.tipo(i.base());
                if (t.vetor() && a.valores.get(i.indice()) instanceof BigInteger k
                        && (k.signum() < 0 || k.compareTo(BigInteger.valueOf(t.comprimento())) >= 0)) {
                    a.erro(i.indice(), "V-INDEX", "Índice " + k + " fora do vetor de tamanho " + t.comprimento());
                }
            }
            default -> { }
        }
        // Uma seleção não cria destino de salto. O loop principal também não.
        var interno = switch (no) {
            case Enquanto c -> c;
            case FacaEnquanto c -> c;
            case Repetir c -> c;
            case Para c -> c;
            default -> destino;
        };
        Percurso.filhos(no, filho -> visitar(filho, interno));
    }

    private void condicao(Expressao e) {
        if (a.tipo(e) != ERRO && !a.tipo(e).equals(LOGICO)) a.erro(e, "R-COND", "Laço exige ashburz");
    }

    private void salto(Comando c, Comando destino) {
        if (destino == null) a.erro(c, "R-SALTO", "Comando fora de laço explícito");
        else a.destinos.put(c, destino);
    }

    private void instantes() {
        Set<No> pendentes = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var g : a.programa().globais()) {
            if (g instanceof VariavelGlobal v && a.tipo(v).equals(INSTANTE) && v.inicial().isEmpty()) {
                pendentes.add(v);
            }
        }
        var comandos = a.programa().setup().comandos();
        for (var c : comandos) {
            if (pendentes.isEmpty()) return;
            if (c == comandos.getFirst() && c instanceof IniciarSerial) continue;
            if (!(c instanceof Atribuicao atrib) || !(atrib.destino() instanceof Nome alvo)
                    || a.simbolo(alvo) == null || !pendentes.contains(a.simbolo(alvo).origem())) {
                a.erro(c, "T-ORDEM", "Inicialize primeiro todos os instantes globais em ash_durb");
                return;
            }
            Percurso.visitar(atrib.valor(), n -> {
                if (n instanceof Chamada) a.erro(n, "T-CHAMADA", "Chamada durante inicialização dos instantes");
                if (n instanceof Nome && a.simbolo(n) != null && pendentes.contains(a.simbolo(n).origem())) {
                    a.erro(n, "T-LEITURA", "Leitura de instante antes da inicialização");
                }
            });
            pendentes.remove(a.simbolo(alvo).origem());
        }
        for (var g : a.programa().globais()) {
            if (pendentes.contains(g)) a.erro(g, "T-INSTANTE", "Falta atribuição inicial em ash_durb");
        }
    }

    private void rotina(Rotina r) {
        if (concluidas.contains(r)) return;
        ativas.add(r);
        Percurso.visitar(r.corpo(), no -> {
            if (no instanceof Chamada c && a.simbolo(c) != null && a.simbolo(c).origem() instanceof Rotina alvo) {
                if (ativas.contains(alvo)) a.erro(c, "C-RECURSAO", "Ciclo de chamadas em " + alvo.nome());
                else rotina(alvo);
            }
        });
        ativas.remove(r);
        concluidas.add(r);
    }
}
