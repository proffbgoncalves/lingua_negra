package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import static br.edu.mordor.ast.Ast.Capacidade.*;
import static br.edu.mordor.semantica.TipoSemantico.numeral;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class VerificadorRecursos {
    private static final Set<Integer> TAXAS = Set.of(9600, 19200, 38400, 57600, 115200);
    private final Analise a;
    private final Map<Integer, Recurso> pinos = new HashMap<>();
    private No primeiraOperacao;
    private int inicializacoes;

    private VerificadorRecursos(Analise a) { this.a = a; }

    public static void verificar(Analise a) {
        var v = new VerificadorRecursos(a);
        Percurso.visitar(a.programa(), v::verificarUso);
        if (v.primeiraOperacao != null && v.inicializacoes == 0) {
            a.erro(v.primeiraOperacao, "S-INICIO", "Uso da serial exige ash_nazg no início de ash_durb");
        }
        a.programa().recursos().forEach(v::verificarPino);
    }

    private void verificarUso(No no) {
        switch (no) {
            case IniciarSerial s -> {
                inicializacoes++;
                var setup = a.programa().setup().comandos();
                if (inicializacoes > 1 || setup.isEmpty() || setup.getFirst() != s) {
                    a.erro(s, "S-ORDEM", "ash_nazg deve ocorrer uma vez, no início de ash_durb");
                }
                var taxa = numeral(s.taxa());
                if (taxa.bitLength() > 31 || !TAXAS.contains(taxa.intValue())) {
                    a.erro(s, "S-TAXA", "Taxa serial não permitida: " + taxa);
                }
            }
            case LeituraDigital l -> exigir(l.recurso(), Set.of(ENTRADA, ENTRADA_PULLUP));
            case LeituraAnalogica l -> exigir(l.recurso(), Set.of(ENTRADA_ANALOGICA));
            case EscritaDigital e -> exigir(e.recurso(), Set.of(SAIDA_DIGITAL));
            case EscritaPwm e -> exigir(e.recurso(), Set.of(SAIDA_PWM));
            default -> {
                if ((no instanceof LeituraSerial || no instanceof Impressao) && primeiraOperacao == null) {
                    primeiraOperacao = no;
                }
            }
        }
    }

    private void exigir(Referencia r, Set<Capacidade> permitidas) {
        var tipo = a.tipo(r);
        if (tipo != TipoSemantico.ERRO && (tipo.capacidade() == null || !permitidas.contains(tipo.capacidade()))) {
            a.erro(r, "P-CAP", "Operação incompatível com o recurso " + tipo);
        }
    }

    private void verificarPino(Recurso r) {
        var p = r.pino();
        boolean analogico = p.banco() == BancoPino.ANALOGICO;
        var n = numeral(p.lexema());
        boolean saida = r.capacidade() == SAIDA_PWM || r.capacidade() == SAIDA_DIGITAL;
        if (saida != r.inicial().isPresent()) {
            a.erro(r, "P-INICIAL", saida ? "Saída exige valor inicial" : "Entrada não aceita valor inicial");
        }
        if (analogico != (r.capacidade() == ENTRADA_ANALOGICA)) {
            a.erro(p, "P-BANCO", "Banco incompatível com a capacidade do recurso");
        }
        if (n.compareTo(BigInteger.valueOf(analogico ? 15 : 69)) > 0) {
            a.erro(p, "P-FAIXA", "Pino ou canal fora da faixa do Mega");
            return;
        }
        int fisico = n.intValue() + (analogico ? 54 : 0);
        var anterior = pinos.putIfAbsent(fisico, r);
        if (anterior != null) a.erro(p, "P-DUP", "Pino " + fisico + " já usado por " + anterior.nome());
        if (fisico <= 1 && (inicializacoes > 0 || primeiraOperacao != null)) {
            a.erro(p, "P-SERIAL", "Pino " + fisico + " reservado pela serial");
        }
        if (r.capacidade() == SAIDA_PWM && !(fisico >= 2 && fisico <= 13 || fisico >= 44 && fisico <= 46)) {
            a.erro(p, "P-PWM", "Pino sem suporte PWM: " + fisico);
        }
    }
}
