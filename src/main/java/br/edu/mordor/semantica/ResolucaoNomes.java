package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import br.edu.mordor.semantica.Analise.Simbolo;
import static br.edu.mordor.semantica.TipoSemantico.*;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

public final class ResolucaoNomes {
    private final Analise a;
    private Map<String, Simbolo> visiveis = new HashMap<>();

    private ResolucaoNomes(Analise a) { this.a = a; }

    public static Analise resolver(String arquivo, Programa programa) {
        var a = new Analise(arquivo, programa);
        new ResolucaoNomes(a).resolver(programa);
        return a;
    }

    private void resolver(Programa p) {
        for (var r : p.recursos()) {
            r.inicial().ifPresent(this::visitar);
            declarar(r, r.nome(), recurso(r.capacidade()), false);
        }
        for (var g : p.globais()) visitar(g);
        // As assinaturas precedem todos os corpos, inclusive para chamadas adiantadas.
        for (var r : p.rotinas()) {
            var tipo = r instanceof Funcao f ? tipo(f.retorno()) : VAZIO;
            declarar(r, r.nome(), tipo, false);
            for (var param : r.parametros()) tipo(param.tipo());
        }
        for (var r : p.rotinas()) escopo(() -> {
            for (var param : r.parametros()) {
                declarar(param, param.nome(), a.tipo(param.tipo()), !(param.tipo() instanceof TipoRecurso));
            }
            r.corpo().comandos().forEach(this::visitar);
        });
        visitar(p.setup());
        visitar(p.loop());
    }

    private void escopo(Runnable corpo) {
        var anterior = visiveis;
        visiveis = new HashMap<>(anterior);
        try { corpo.run(); } finally { visiveis = anterior; }
    }

    private String chave(String nome) { return Normalizer.normalize(nome, Normalizer.Form.NFC); }

    private void declarar(No no, String nome, TipoSemantico tipo, boolean mutavel) {
        var simbolo = new Simbolo(chave(nome), tipo, no, mutavel);
        if (visiveis.putIfAbsent(simbolo.nome(), simbolo) != null) {
            a.erro(no, "N-DUP", "Nome já visível: " + nome);
        }
        a.simbolos.put(no, simbolo);
        a.tipos.put(no, tipo);
    }

    private void usar(No no, String nome, boolean chamada) {
        var simbolo = visiveis.get(chave(nome));
        if (simbolo == null) {
            a.erro(no, "N-NOME", "Nome não declarado: " + nome);
        } else if (chamada != (simbolo.origem() instanceof Rotina)) {
            a.erro(no, "N-USO", chamada ? "Não é uma rotina: " + nome : "Rotina exige chamada: " + nome);
        } else {
            a.simbolos.put(no, simbolo);
            a.tipos.put(no, simbolo.tipo());
        }
    }

    private void visitar(No no) {
        switch (no) {
            case Nome n -> usar(n, n.nome(), false);
            case Chamada c -> {
                usar(c, c.nome(), true);
                c.argumentos().forEach(this::visitar);
            }
            case Bloco b -> escopo(() -> b.comandos().forEach(this::visitar));
            case Para p -> escopo(() -> Percurso.filhos(p, this::visitar));
            case Se s -> {
                visitar(s.condicao());
                escopo(() -> {
                    s.vinculoUl().ifPresent(nome -> declarar(s, nome, BYTE, false));
                    s.entao().comandos().forEach(this::visitar);
                });
                s.senao().ifPresent(this::visitar);
            }
            case VariavelGlobal v -> {
                v.inicial().ifPresent(this::visitar);
                declarar(v, v.nome(), tipo(v.tipo()), true);
            }
            case ConstanteGlobal c -> {
                visitar(c.valor());
                declarar(c, c.nome(), tipo(c.tipo()), false);
            }
            case VariavelLocal v -> {
                visitar(v.inicial());
                declarar(v, v.nome(), tipo(v.tipo()), true);
            }
            case ConstanteLocal c -> {
                visitar(c.valor());
                declarar(c, c.nome(), tipo(c.tipo()), false);
            }
            case TipoParametro t -> tipo(t);
            default -> Percurso.filhos(no, this::visitar);
        }
    }

    private TipoSemantico tipo(TipoParametro t) {
        TipoSemantico valor = switch (t) {
            case TipoRecurso r -> recurso(r.capacidade());
            case TipoEspecial e -> switch (e.categoria()) {
                case DURACAO -> DURACAO;
                case INSTANTE -> INSTANTE;
                case TEXTO -> TEXTO;
                case BYTE_OPCIONAL -> OPCIONAL;
            };
            case TipoBase b -> base(b);
            case TipoVetor v -> {
                var elem = tipo(v.elemento());
                var tamanho = numeral(v.comprimento());
                if (tamanho.signum() <= 0 || tamanho.compareTo(java.math.BigInteger.valueOf(256)) > 0) {
                    a.erro(v, "V-TAMANHO", "Comprimento deve estar entre 1 e 256");
                    yield ERRO;
                }
                yield elem == ERRO ? ERRO : new TipoSemantico(elem.base(), elem.largura(), tamanho.intValue(), null);
            }
            default -> throw new IllegalArgumentException(t.toString());
        };
        a.tipos.put(t, valor);
        return valor;
    }

    private TipoSemantico base(TipoBase b) {
        boolean sinal = b.lexema().equals("ashum");
        if (sinal || b.lexema().equals("ashuk")) {
            var bits = numeral(b.largura().orElse(sinal ? "32" : "8"));
            if (bits.bitLength() <= 6 && (bits.intValue() == 8 || bits.intValue() == 16 || bits.intValue() == 32)) {
                return inteiro(sinal, bits.intValue());
            }
        } else if (b.largura().isEmpty()) {
            return switch (b.lexema()) {
                case "ashburz" -> LOGICO;
                case "burzash" -> NIVEL;
                case "ashum_nazg" -> FLOAT;
                default -> throw new IllegalArgumentException(b.lexema());
            };
        }
        a.erro(b, "T-LARGURA", "Largura inválida para " + b.lexema());
        return ERRO;
    }
}
