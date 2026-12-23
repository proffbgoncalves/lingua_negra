package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.Capacidade;
import java.math.BigInteger;

public record TipoSemantico(Base base, int largura, int comprimento, Capacidade capacidade) {
    public enum Base { ASSINADO, SEM_SINAL, FLOAT, LOGICO, NIVEL, DURACAO, INSTANTE,
        TEXTO, OPCIONAL, RECURSO, VAZIO, ERRO }

    public static final TipoSemantico ERRO = simples(Base.ERRO);
    public static final TipoSemantico INT = inteiro(true, 32);
    public static final TipoSemantico BYTE = inteiro(false, 8);
    public static final TipoSemantico FLOAT = simples(Base.FLOAT);
    public static final TipoSemantico LOGICO = simples(Base.LOGICO);
    public static final TipoSemantico NIVEL = simples(Base.NIVEL);
    public static final TipoSemantico DURACAO = simples(Base.DURACAO);
    public static final TipoSemantico INSTANTE = simples(Base.INSTANTE);
    public static final TipoSemantico OPCIONAL = simples(Base.OPCIONAL);
    public static final TipoSemantico TEXTO = simples(Base.TEXTO);
    public static final TipoSemantico VAZIO = simples(Base.VAZIO);

    private static TipoSemantico simples(Base base) {
        return new TipoSemantico(base, 0, 0, null);
    }

    public static TipoSemantico recurso(Capacidade capacidade) {
        return new TipoSemantico(Base.RECURSO, 0, 0, capacidade);
    }

    public static TipoSemantico inteiro(boolean sinal, int bits) {
        return new TipoSemantico(sinal ? Base.ASSINADO : Base.SEM_SINAL, bits, 0, null);
    }

    public boolean inteiro() {
        return !vetor() && (base == Base.ASSINADO || base == Base.SEM_SINAL);
    }

    public boolean vetor() { return comprimento > 0; }
    public TipoSemantico elemento() { return new TipoSemantico(base, largura, 0, null); }

    public static BigInteger numeral(String texto) {
        if (texto.startsWith("0x")) return new BigInteger(texto.substring(2), 16);
        if (texto.startsWith("0b")) return new BigInteger(texto.substring(2), 2);
        return new BigInteger(texto);
    }

    @Override
    public String toString() {
        if (vetor()) return "[" + elemento() + "; " + comprimento + "]";
        return switch (base) {
            case ASSINADO -> "ashum<" + largura + ">";
            case SEM_SINAL -> "ashuk<" + largura + ">";
            case RECURSO -> capacidade.toString();
            default -> base.toString();
        };
    }
}
