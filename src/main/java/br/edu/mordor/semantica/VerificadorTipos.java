package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import static br.edu.mordor.semantica.TipoSemantico.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

public final class VerificadorTipos {
    private final Analise a;
    private TipoSemantico retorno = VAZIO;

    private VerificadorTipos(Analise a) { this.a = a; }

    public static void verificar(Analise a) {
        new VerificadorTipos(a).visitar(a.programa());
    }

    private void visitar(No no) {
        switch (no) {
            case Rotina r -> {
                retorno = a.tipo(r);
                if (retorno.equals(TEXTO)) a.erro(r, "T-TEXTO", "Rotina não pode retornar texto");
                for (var p : r.parametros()) {
                    if (a.tipo(p).equals(TEXTO)) a.erro(p, "T-TEXTO", "Parâmetro textual não permitido");
                }
                visitar(r.corpo());
                retorno = VAZIO;
            }
            case VariavelGlobal g -> {
                if (a.tipo(g).equals(INSTANTE)) {
                    if (g.inicial().isPresent()) a.erro(g, "T-INSTANTE", "Inicialize o instante em ash_durb");
                } else if (g.inicial().isEmpty()) a.erro(g, "T-INICIAL", "Global exige inicializador");
                g.inicial().ifPresent(e -> inicial(g, e, true));
            }
            case ConstanteGlobal g -> inicial(g, g.valor(), true);
            case ConstanteLocal c -> inicial(c, c.valor(), true);
            case VariavelLocal v -> inicial(v, v.inicial(), false);
            case Recurso r -> r.inicial().ifPresent(e ->
                    expr(e, r.capacidade() == Capacidade.SAIDA_PWM ? BYTE : NIVEL));
            case Atribuicao c -> expr(c.valor(), expr(c.destino(), null));
            case Retorno r -> r.valor().ifPresent(e -> expr(e, retorno));
            case EscritaPwm c -> expr(c.valor(), BYTE);
            case Impressao c -> expr(c.valor(), c.formato() == FormatoSerial.BYTE_BRUTO ? BYTE : null);
            case Selecao s -> {
                var tipo = expr(s.seletor(), null);
                for (var c : s.casos()) {
                    expr(c.valor(), tipo);
                    visitar(c.corpo());
                }
                s.padrao().ifPresent(this::visitar);
            }
            case ChamadaComando c -> chamada(c.chamada(), true);
            case Expressao e -> expr(e, null);
            default -> Percurso.filhos(no, this::visitar);
        }
    }

    private void inicial(Declaracao d, Expressao e, boolean exigeConstante) {
        var esperado = a.tipo(d);
        if (esperado.equals(TEXTO) && a.simbolo(d).mutavel()) {
            a.erro(d, "T-TEXTO", "Texto exige declaração krimp");
        }
        var tipo = expr(e, esperado);
        if (tipo == ERRO || esperado == ERRO) return;
        if (!tipo.equals(esperado)) {
            a.erro(e, "T-TIPO", "Esperado " + esperado + ", recebido " + tipo);
        } else if (exigeConstante && !a.valores.containsKey(e)) {
            a.erro(e, "T-CONST", "Inicializador precisa ser constante");
        } else if (!a.simbolo(d).mutavel() && a.valores.containsKey(e)) {
            a.valores.put(d, a.valores.get(e));
        }
    }

    private TipoSemantico erro(No no, String codigo, String texto) {
        a.erro(no, codigo, texto);
        return ERRO;
    }

    private TipoSemantico expr(Expressao e, TipoSemantico contexto) {
        TipoSemantico t = switch (e) {
            case Nome n -> {
                var s = a.simbolo(n);
                if (s != null) a.constante(s.origem()).ifPresent(v -> a.valores.put(n, v));
                yield a.tipo(n);
            }
            case Literal l -> literal(l, contexto);
            case Binaria b -> binaria(b, contexto);
            case Unaria u -> unaria(u, contexto);
            case Conversao c -> conversao(c);
            case OperacaoBits b -> bits(b);
            case Duracao d -> duracao(d);
            case LeituraDigital l -> NIVEL;
            case LeituraAnalogica l -> inteiro(false, 16);
            case LeituraSerial l -> OPCIONAL;
            case Relogio r -> INSTANTE;
            case Chamada c -> chamada(c, false);
            case Lista l -> lista(l, contexto);
            case Indice i -> {
                var base = expr(i.base(), null);
                var indice = expr(i.indice(), null);
                if (base == ERRO || indice == ERRO) yield ERRO;
                if (!base.vetor() || !indice.inteiro()) yield erro(i, "V-TIPO", "Esperado vetor e índice inteiro");
                if (a.valores.get(i.indice()) instanceof BigInteger k && k.signum() >= 0
                        && k.compareTo(BigInteger.valueOf(base.comprimento())) < 0
                        && a.valores.get(i.base()) instanceof List<?> dados) {
                    a.valores.put(i, dados.get(k.intValue()));
                }
                yield base.elemento();
            }
            default -> throw new IllegalArgumentException(e.toString());
        };
        a.tipos.put(e, t);
        return t;
    }

    private TipoSemantico chamada(Chamada c, boolean comando) {
        var s = a.simbolo(c);
        var params = s == null ? List.<Parametro>of() : ((Rotina) s.origem()).parametros();
        for (int i = 0; i < c.argumentos().size(); i++) {
            expr(c.argumentos().get(i), i < params.size() ? a.tipo(params.get(i)) : null);
        }
        if (!comando && a.tipo(c).equals(VAZIO)) return erro(c, "T-VAZIO", "Procedimento não produz valor");
        return a.tipo(c);
    }

    private TipoSemantico lista(Lista l, TipoSemantico contexto) {
        if (contexto == null || !contexto.vetor()) return erro(l, "V-LISTA", "Lista exige contexto vetorial");
        var valores = new ArrayList<>();
        boolean valido = true;
        for (var e : l.elementos()) {
            var t = expr(e, contexto.elemento());
            if (t == ERRO) valido = false;
            else if (!t.equals(contexto.elemento())) {
                erro(e, "V-TIPO", "Elemento incompatível com " + contexto.elemento());
                valido = false;
            }
            a.constante(e).ifPresent(valores::add);
        }
        if (valores.size() == l.elementos().size()) a.valores.put(l, List.copyOf(valores));
        return valido ? contexto : ERRO;
    }

    private TipoSemantico literal(Literal l, TipoSemantico contexto) {
        return switch (l.categoria()) {
            case INTEIRO -> valor(l, contexto != null && contexto.inteiro() ? contexto : INT, numeral(l.lexema()));
            case FLUTUANTE -> valor(l, FLOAT, Float.parseFloat(l.lexema()));
            case BOOLEANO -> valor(l, LOGICO, l.lexema().equals("ash"));
            case NIVEL -> valor(l, NIVEL, l.lexema().equals("burz_ash"));
            case TEXTO -> valor(l, TEXTO, l.lexema());
        };
    }

    private TipoSemantico valor(Expressao e, TipoSemantico tipo, Object v) {
        if (v instanceof BigInteger n) {
            if (tipo.equals(DURACAO) && (n.signum() < 0 || n.bitLength() > 32)) {
                return erro(e, "T-RANGE", "Duração fora de uint32");
            }
            if (tipo.inteiro()) {
                boolean sinal = tipo.base() == Base.ASSINADO;
                if ((!sinal && n.signum() < 0) || n.bitLength() > tipo.largura() - (sinal ? 1 : 0)) {
                    return erro(e, "I-RANGE", "Valor fora da faixa de " + tipo);
                }
            }
        }
        if (v instanceof Float f && !Float.isFinite(f)) return erro(e, "F-RANGE", "Float não finito");
        a.valores.put(e, v);
        return tipo;
    }

    public static BigInteger diferencaInstantes(BigInteger fim, BigInteger inicio) {
        return fim.subtract(inicio).mod(BigInteger.ONE.shiftLeft(32));
    }

    private TipoSemantico duracao(Duracao d) {
        var divisor = numeral(d.denominador());
        if (divisor.signum() == 0) return erro(d, "T-RANGE", "Denominador zero");
        var partes = numeral(d.numerador()).multiply(BigInteger.valueOf(1000)).divideAndRemainder(divisor);
        if (partes[1].signum() != 0) return erro(d, "T-RANGE", "Fração de milissegundo");
        return valor(d, DURACAO, partes[0]);
    }

    private TipoSemantico conversao(Conversao c) {
        var fonte = expr(c.valor(), null);
        var destino = a.tipo(c.destino());
        if (fonte == ERRO || destino == ERRO) return ERRO;
        if (!(fonte.inteiro() || fonte.equals(FLOAT)) || !(destino.inteiro() || destino.equals(FLOAT))) {
            return erro(c, "T-CONV", "Conversão exige tipos numéricos");
        }
        Object v = a.valores.get(c.valor());
        if (v == null) return destino;
        if (destino.equals(FLOAT)) return valor(c, destino, ((Number) v).floatValue());
        return valor(c, destino, v instanceof Float f ? new BigDecimal(f.doubleValue()).toBigInteger() : v);
    }

    private TipoSemantico unaria(Unaria u, TipoSemantico contexto) {
        if (u.operador() == OpUnaria.NEGATIVO && u.operando() instanceof Literal l
                && l.categoria() == CategoriaLiteral.INTEIRO) {
            var t = contexto != null && contexto.inteiro() ? contexto : INT;
            a.tipos.put(l, t);
            a.valores.put(l, numeral(l.lexema()));
            return valor(u, t, numeral(l.lexema()).negate());
        }
        var t = expr(u.operando(), contexto);
        if (t == ERRO) return ERRO;
        boolean logico = u.operador() == OpUnaria.NAO;
        if (logico ? !t.equals(LOGICO) : !t.inteiro() && !t.equals(FLOAT)) {
            return erro(u, "T-OP", "Operador unário incompatível com " + t);
        }
        var v = a.valores.get(u.operando());
        if (v == null) return t;
        if (logico) return valor(u, t, !(Boolean) v);
        if (v instanceof Float f) return valor(u, t, -f);
        return valor(u, t, ((BigInteger) v).negate());
    }

    // Só numerais e operações inteiras sem tipo próprio recebem o contexto do outro lado.
    private boolean semTipo(Expressao e) {
        return switch (e) {
            case Literal l -> l.categoria() == CategoriaLiteral.INTEIRO;
            case Unaria u -> u.operador() == OpUnaria.NEGATIVO && semTipo(u.operando());
            case Binaria b -> switch (b.operador()) {
                case SOMA, SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO -> semTipo(b.esquerda()) && semTipo(b.direita());
                default -> false;
            };
            default -> false;
        };
    }

    private TipoSemantico binaria(Binaria b, TipoSemantico contexto) {
        var op = b.operador();
        boolean igualdade = op == OpBinaria.IGUAL || op == OpBinaria.DIFERENTE;
        boolean logica = op == OpBinaria.E || op == OpBinaria.OU;
        boolean compara = igualdade || switch (op) {
            case MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL -> true;
            default -> false;
        };
        if (compara || logica) contexto = null;
        var esq = b.esquerda();
        var dir = b.direita();
        TipoSemantico t, outro;
        if (semTipo(esq) && !semTipo(dir)) {
            outro = expr(dir, null);
            t = expr(esq, outro);
        } else {
            t = expr(esq, semTipo(esq) ? contexto : null);
            outro = expr(dir, semTipo(dir) ? t : null);
        }
        if (t == ERRO || outro == ERRO) return ERRO;
        if (!t.equals(outro)) return erro(b, "T-TIPO", "Operandos diferentes: " + t + " e " + outro);
        if (t.equals(INSTANTE) && op == OpBinaria.SUBTRACAO) return DURACAO;
        boolean numero = t.inteiro() || t.equals(FLOAT);
        boolean valido;
        if (logica) valido = t.equals(LOGICO);
        else if (compara) valido = numero || t.equals(DURACAO) || igualdade && (t.equals(LOGICO) || t.equals(NIVEL));
        else if (op == OpBinaria.RESTO) valido = t.inteiro();
        else valido = numero || t.equals(DURACAO) && (op == OpBinaria.SOMA || op == OpBinaria.SUBTRACAO);
        if (!valido) return erro(b, "T-OP", "Operação " + op + " inválida para " + t);

        var x = a.valores.get(esq);
        var y = a.valores.get(dir);
        if ((op == OpBinaria.DIVISAO || op == OpBinaria.RESTO) && y instanceof Number n && n.doubleValue() == 0) {
            return erro(b, t.equals(FLOAT) ? "F-ZERO" : "I-ZERO", "Divisor zero");
        }
        if (x == null || y == null) return compara || logica ? LOGICO : t;
        if (logica) return valor(b, LOGICO, op == OpBinaria.E ? (Boolean)x && (Boolean)y : (Boolean)x || (Boolean)y);
        if (compara) {
            int cmp;
            if (x instanceof Float f) cmp = f.floatValue() == (Float)y ? 0 : Float.compare(f, (Float)y);
            else if (x instanceof Boolean v) cmp = Boolean.compare(v, (Boolean)y);
            else cmp = ((BigInteger)x).compareTo((BigInteger)y);
            return valor(b, LOGICO, switch (op) {
                case IGUAL -> cmp == 0;
                case DIFERENTE -> cmp != 0;
                case MENOR -> cmp < 0;
                case MAIOR -> cmp > 0;
                case MENOR_IGUAL -> cmp <= 0;
                case MAIOR_IGUAL -> cmp >= 0;
                default -> throw new IllegalStateException();
            });
        }
        if (x instanceof Float f) {
            float g = (Float)y;
            return valor(b, FLOAT, switch (op) {
                case SOMA -> f + g;
                case SUBTRACAO -> f - g;
                case MULTIPLICACAO -> f * g;
                case DIVISAO -> f / g;
                default -> throw new IllegalStateException();
            });
        }
        var n = (BigInteger)x;
        var m = (BigInteger)y;
        if (op == OpBinaria.RESTO && t.base() == Base.ASSINADO
                && n.equals(BigInteger.ONE.shiftLeft(t.largura()-1).negate()) && m.equals(BigInteger.ONE.negate())) {
            return erro(b, "I-RANGE", "Quociente fora da faixa no cálculo do resto");
        }
        return valor(b, t, switch (op) {
            case SOMA -> n.add(m);
            case SUBTRACAO -> n.subtract(m);
            case MULTIPLICACAO -> n.multiply(m);
            case DIVISAO -> n.divide(m);
            case RESTO -> n.remainder(m);
            default -> throw new IllegalStateException();
        });
    }

    private TipoSemantico bits(OperacaoBits b) {
        var largura = numeral(b.largura());
        int w = largura.intValue();
        if (largura.bitLength() > 6 || w != 8 && w != 16 && w != 32) {
            return erro(b, "T-LARGURA", "Bits exigem largura 8, 16 ou 32");
        }
        var t = inteiro(false, w);
        boolean desloca = b.operador() == OpBits.DESLOCAR_ESQUERDA || b.operador() == OpBits.DESLOCAR_DIREITA;
        for (int i = 0; i < b.operandos().size(); i++) {
            var e = b.operandos().get(i);
            boolean contagem = desloca && i == 1;
            var tipo = expr(e, contagem ? null : t);
            if (tipo == ERRO) return ERRO;
            if (contagem ? !tipo.inteiro() : !tipo.equals(t)) return erro(e, "T-OP", "Operando de bits inválido");
        }
        var x = (BigInteger)a.valores.get(b.operandos().getFirst());
        var y = (BigInteger)a.valores.get(b.operandos().getLast());
        if (desloca && y != null && (y.signum() < 0 || y.compareTo(largura) >= 0)) {
            return erro(b, "B-SHIFT", "Deslocamento fora de 0 a " + (w - 1));
        }
        if (x == null || y == null) return t;
        return valor(b, t, switch (b.operador()) {
            case E -> x.and(y);
            case OU -> x.or(y);
            case XOR -> x.xor(y);
            case NAO -> x.xor(BigInteger.ONE.shiftLeft(w).subtract(BigInteger.ONE));
            case DESLOCAR_ESQUERDA -> x.shiftLeft(y.intValue());
            case DESLOCAR_DIREITA -> x.shiftRight(y.intValue());
        });
    }
}
