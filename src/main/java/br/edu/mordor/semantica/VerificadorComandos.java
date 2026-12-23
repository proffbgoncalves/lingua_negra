package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import static br.edu.mordor.semantica.TipoSemantico.*;
import java.util.HashSet;

public final class VerificadorComandos {
    private final Analise a;

    private VerificadorComandos(Analise a) { this.a = a; }

    public static void verificar(Analise a) {
        var v = new VerificadorComandos(a);
        var p = a.programa();
        p.recursos().forEach(v::inicial);
        for (var r : p.rotinas()) {
            if (r instanceof Funcao && !garanteRetorno(r.corpo())) {
                a.erro(r, "C-CAMINHO", "Função sem retorno garantido: " + r.nome());
            }
            Percurso.visitar(r.corpo(), n -> v.verificar(n, a.tipo(r)));
        }
        Percurso.visitar(p.setup(), n -> v.verificar(n, VAZIO));
        Percurso.visitar(p.loop(), n -> v.verificar(n, VAZIO));
    }

    private void verificar(No no, TipoSemantico retorno) {
        switch (no) {
            case Atribuicao c -> atribuicao(c);
            case Chamada c -> chamada(c);
            case Se c -> exigir(c.condicao(), c.vinculoUl().isPresent() ? OPCIONAL : LOGICO);
            case Selecao s -> selecao(s);
            case Espera c -> exigir(c.duracao(), DURACAO);
            case EscritaDigital c -> exigir(c.nivel(), NIVEL);
            case EscritaPwm c -> exigir(c.valor(), BYTE);
            case Impressao c -> {
                var tipo = a.tipo(c.valor());
                if (c.formato() == FormatoSerial.BYTE_BRUTO) exigir(c.valor(), BYTE);
                else if (tipo.vetor() || tipo.capacidade() != null || tipo.equals(INSTANTE)
                        || tipo.equals(OPCIONAL) || tipo.equals(VAZIO)) {
                    a.erro(c.valor(), "C-IMPRESSAO", "Não se imprime " + tipo);
                }
            }
            case Retorno r -> {
                if (r.valor().isPresent() == retorno.equals(VAZIO)) {
                    a.erro(r, "C-RETORNO", "Retorno incompatível com " + retorno);
                } else r.valor().ifPresent(e -> exigir(e, retorno));
            }
            default -> { }
        }
    }

    private void inicial(Recurso recurso) {
        recurso.inicial().ifPresent(e -> {
            exigir(e, recurso.capacidade() == Capacidade.SAIDA_PWM ? BYTE : NIVEL);
            if (a.tipo(e) != ERRO && a.constante(e).isEmpty()) {
                a.erro(e, "C-INICIAL", "Saída exige valor constante");
            }
        });
    }

    private void exigir(Expressao e, TipoSemantico esperado) {
        var tipo = a.tipo(e);
        if (tipo != ERRO && esperado != ERRO && !tipo.equals(esperado)) {
            a.erro(e, "C-TIPO", "Esperado " + esperado + ", recebido " + tipo);
        }
    }

    // O percurso também alcança inicialização e atualização de durb_nazg.
    private void atribuicao(Atribuicao c) {
        Expressao base = c.destino();
        while (base instanceof Indice i) base = i.base();
        var s = a.simbolo(base);
        if (s != null && !s.mutavel()) a.erro(c, "C-ESCRITA", "Não se pode alterar " + s.nome());
        exigir(c.valor(), a.tipo(c.destino()));
    }

    private void chamada(Chamada c) {
        var s = a.simbolo(c);
        if (s == null) return;
        var parametros = ((Rotina)s.origem()).parametros();
        if (c.argumentos().size() != parametros.size()) {
            a.erro(c, "C-ARG", c.nome() + " exige " + parametros.size() + " argumento(s)");
            return;
        }
        for (int i = 0; i < parametros.size(); i++) exigir(c.argumentos().get(i), a.tipo(parametros.get(i)));
    }

    private void selecao(Selecao s) {
        var tipo = a.tipo(s.seletor());
        if (tipo == ERRO) return;
        if (!tipo.inteiro() && !tipo.equals(LOGICO) && !tipo.equals(NIVEL)) {
            a.erro(s.seletor(), "C-SELETOR", "Seleção exige inteiro, lógico ou nível");
            return;
        }
        var vistos = new HashSet<>();
        for (var caso : s.casos()) {
            var e = caso.valor();
            if (a.tipo(e) == ERRO) continue;
            exigir(e, tipo);
            if (a.constante(e).isEmpty()) a.erro(e, "C-CASO", "Caso exige expressão constante");
            else if (!vistos.add(a.valores.get(e))) a.erro(e, "C-DUP", "Caso repetido após avaliação");
        }
    }

    private static boolean garanteRetorno(Bloco bloco) {
        for (var comando : bloco.comandos()) {
            if (comando instanceof Retorno) return true;
            if (comando instanceof Se s && garanteRetorno(s.entao())
                    && s.senao().filter(VerificadorComandos::garanteRetorno).isPresent()) return true;
            if (comando instanceof Selecao s && s.padrao().filter(VerificadorComandos::garanteRetorno).isPresent()
                    && s.casos().stream().allMatch(c -> garanteRetorno(c.corpo()))) return true;
        }
        return false;
    }
}
