package br.edu.mordor.ast;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Ast {
    private Ast() {}

    // A mesma convenção do ANTLR: linha a partir de 1 e coluna a partir de 0.
    public record Posicao(int linha, int coluna) {
        public Posicao {
            if (linha < 1 || coluna < 0) throw new IllegalArgumentException("Posição inválida");
        }
    }

    public interface No { Posicao posicao(); }
    public interface Expressao extends No {}
    public interface Referencia extends Expressao {}
    public interface Declaracao extends No {}
    public interface Comando extends No {}

    public enum CategoriaLiteral { INTEIRO, FLUTUANTE, TEXTO, BOOLEANO, NIVEL }
    public enum OpUnaria { NEGATIVO, NAO }
    public enum OpBinaria {
        SOMA, SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO,
        MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL, IGUAL, DIFERENTE, E, OU
    }

    public enum OpBits { E, OU, XOR, NAO, DESLOCAR_ESQUERDA, DESLOCAR_DIREITA }

    // Os lexemas numéricos são preservados até a análise semântica.
    public record Literal(CategoriaLiteral categoria, String lexema, Posicao posicao) implements Expressao {
        public Literal {
            Objects.requireNonNull(categoria, "categoria");
            Objects.requireNonNull(lexema, "lexema");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Nome(String nome, Posicao posicao) implements Referencia {
        public Nome {
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Indice(Expressao base, Expressao indice, Posicao posicao) implements Referencia {
        public Indice {
            Objects.requireNonNull(base, "base");
            Objects.requireNonNull(indice, "indice");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Lista(List<Expressao> elementos, Posicao posicao) implements Expressao {
        public Lista {
            elementos = List.copyOf(elementos);
            Objects.requireNonNull(posicao, "posicao");
            if (elementos.isEmpty()) throw new IllegalArgumentException("Lista vazia");
        }
    }

    public record Chamada(String nome, List<Expressao> argumentos, Posicao posicao) implements Expressao {
        public Chamada {
            Objects.requireNonNull(nome, "nome");
            argumentos = List.copyOf(argumentos);
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Unaria(OpUnaria operador, Expressao operando, Posicao posicao) implements Expressao {
        public Unaria {
            Objects.requireNonNull(operador, "operador");
            Objects.requireNonNull(operando, "operando");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Binaria(OpBinaria operador, Expressao esquerda, Expressao direita, Posicao posicao) implements Expressao {
        public Binaria {
            Objects.requireNonNull(operador, "operador");
            Objects.requireNonNull(esquerda, "esquerda");
            Objects.requireNonNull(direita, "direita");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Conversao(TipoBase destino, Expressao valor, Posicao posicao) implements Expressao {
        public Conversao {
            Objects.requireNonNull(destino, "destino");
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record OperacaoBits(OpBits operador, String largura, List<Expressao> operandos, Posicao posicao) implements Expressao {
        public OperacaoBits {
            Objects.requireNonNull(operador, "operador");
            Objects.requireNonNull(largura, "largura");
            operandos = List.copyOf(operandos);
            Objects.requireNonNull(posicao, "posicao");
            int quantidade = operador == OpBits.NAO ? 1 : 2;
            if (operandos.size() != quantidade) {
                throw new IllegalArgumentException(operador + " exige " + quantidade + " operando(s)");
            }
        }
    }

    public record Duracao(String numerador, String denominador, Posicao posicao) implements Expressao {
        public Duracao {
            Objects.requireNonNull(numerador, "numerador");
            Objects.requireNonNull(denominador, "denominador");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record LeituraDigital(Nome recurso, Posicao posicao) implements Expressao {
        public LeituraDigital {
            Objects.requireNonNull(recurso, "recurso");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record LeituraAnalogica(Nome recurso, Posicao posicao) implements Expressao {
        public LeituraAnalogica {
            Objects.requireNonNull(recurso, "recurso");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record LeituraSerial(Posicao posicao) implements Expressao {
        public LeituraSerial {
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Relogio(Posicao posicao) implements Expressao {
        public Relogio {
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    // Programa, declarações e tipos sintáticos. A validação de faixas cabe à semântica.

    public interface Global extends Declaracao {}

    public interface Rotina extends Declaracao { String nome(); List<Parametro> parametros(); Bloco corpo(); }

    public interface TipoParametro extends No {}

    public interface Tipo extends TipoParametro {}

    public enum Capacidade { ENTRADA, ENTRADA_PULLUP, ENTRADA_ANALOGICA, SAIDA_DIGITAL, SAIDA_PWM }

    public enum BancoPino { DIGITAL, ANALOGICO }

    public record Programa(List<Recurso> recursos, List<Global> globais, List<Rotina> rotinas,
            Bloco setup, Bloco loop, Posicao posicao)
            implements No {
        public Programa {
            recursos = List.copyOf(recursos);
            globais = List.copyOf(globais);
            rotinas = List.copyOf(rotinas);
            Objects.requireNonNull(setup, "setup");
            Objects.requireNonNull(loop, "loop");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Pino(BancoPino banco, String lexema, Posicao posicao)
            implements No {
        public Pino {
            Objects.requireNonNull(banco, "banco");
            Objects.requireNonNull(lexema, "lexema");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Recurso(Capacidade capacidade, String nome, Pino pino,
            Optional<Expressao> inicial, Posicao posicao)
            implements Declaracao {
        public Recurso {
            Objects.requireNonNull(capacidade, "capacidade");
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(pino, "pino");
            Objects.requireNonNull(inicial, "inicial");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record TipoBase(String lexema, Optional<String> largura, Posicao posicao)
            implements Tipo {
        public TipoBase {
            Objects.requireNonNull(lexema, "lexema");
            Objects.requireNonNull(largura, "largura");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record TipoVetor(TipoBase elemento, String comprimento, Posicao posicao)
            implements Tipo {
        public TipoVetor {
            Objects.requireNonNull(elemento, "elemento");
            Objects.requireNonNull(comprimento, "comprimento");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public enum Especial { DURACAO, INSTANTE, TEXTO, BYTE_OPCIONAL }

    public record TipoEspecial(Especial categoria, Posicao posicao)
            implements Tipo {
        public TipoEspecial {
            Objects.requireNonNull(categoria, "categoria");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record TipoRecurso(Capacidade capacidade, Posicao posicao)
            implements TipoParametro {
        public TipoRecurso {
            Objects.requireNonNull(capacidade, "capacidade");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Parametro(TipoParametro tipo, String nome, Posicao posicao)
            implements Declaracao {
        public Parametro {
            Objects.requireNonNull(tipo, "tipo");
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record VariavelGlobal(Tipo tipo, String nome, Optional<Expressao> inicial,
            Posicao posicao)
            implements Global {
        public VariavelGlobal {
            Objects.requireNonNull(tipo, "tipo");
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(inicial, "inicial");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record ConstanteGlobal(Tipo tipo, String nome, Expressao valor, Posicao posicao)
            implements Global {
        public ConstanteGlobal {
            Objects.requireNonNull(tipo, "tipo");
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Funcao(Tipo retorno, String nome, List<Parametro> parametros, Bloco corpo,
            Posicao posicao)
            implements Rotina {
        public Funcao {
            Objects.requireNonNull(retorno, "retorno");
            Objects.requireNonNull(nome, "nome");
            parametros = List.copyOf(parametros);
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Procedimento(String nome, List<Parametro> parametros, Bloco corpo,
            Posicao posicao)
            implements Rotina {
        public Procedimento {
            Objects.requireNonNull(nome, "nome");
            parametros = List.copyOf(parametros);
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    // Declarações locais são comandos para preservar a ordem e o ponto de visibilidade.

    public record Bloco(List<Comando> comandos, Posicao posicao)
            implements No {
        public Bloco {
            comandos = List.copyOf(comandos);
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record VariavelLocal(Tipo tipo, String nome, Expressao inicial, Posicao posicao)
            implements Declaracao, Comando {
        public VariavelLocal {
            Objects.requireNonNull(tipo, "tipo");
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(inicial, "inicial");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record ConstanteLocal(Tipo tipo, String nome, Expressao valor, Posicao posicao)
            implements Declaracao, Comando {
        public ConstanteLocal {
            Objects.requireNonNull(tipo, "tipo");
            Objects.requireNonNull(nome, "nome");
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    // Ações, atribuições e controle de fluxo.

    public enum FormatoSerial { TEXTO, TEXTO_COM_QUEBRA, BYTE_BRUTO }

    public record IniciarSerial(String taxa, Posicao posicao)
            implements Comando {
        public IniciarSerial {
            Objects.requireNonNull(taxa, "taxa");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Impressao(FormatoSerial formato, Expressao valor, Posicao posicao)
            implements Comando {
        public Impressao {
            Objects.requireNonNull(formato, "formato");
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record EscritaDigital(Expressao nivel, Referencia recurso, Posicao posicao)
            implements Comando {
        public EscritaDigital {
            Objects.requireNonNull(nivel, "nivel");
            Objects.requireNonNull(recurso, "recurso");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record EscritaPwm(Referencia recurso, Expressao valor, Posicao posicao)
            implements Comando {
        public EscritaPwm {
            Objects.requireNonNull(recurso, "recurso");
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Espera(Expressao duracao, Posicao posicao)
            implements Comando {
        public Espera {
            Objects.requireNonNull(duracao, "duracao");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record ChamadaComando(Chamada chamada, Posicao posicao)
            implements Comando {
        public ChamadaComando {
            Objects.requireNonNull(chamada, "chamada");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Atribuicao(Referencia destino, Expressao valor, Posicao posicao)
            implements Comando {
        public Atribuicao {
            Objects.requireNonNull(destino, "destino");
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Se(Expressao condicao, Optional<String> vinculoUl, Bloco entao,
            Optional<Bloco> senao, Posicao posicao)
            implements Comando {
        public Se {
            Objects.requireNonNull(condicao, "condicao");
            Objects.requireNonNull(vinculoUl, "vinculoUl");
            Objects.requireNonNull(entao, "entao");
            Objects.requireNonNull(senao, "senao");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Caso(Expressao valor, Bloco corpo, Posicao posicao)
            implements No {
        public Caso {
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Selecao(Expressao seletor, List<Caso> casos, Optional<Bloco> padrao,
            Posicao posicao)
            implements Comando {
        public Selecao {
            Objects.requireNonNull(seletor, "seletor");
            casos = List.copyOf(casos);
            Objects.requireNonNull(padrao, "padrao");
            Objects.requireNonNull(posicao, "posicao");
            if (casos.isEmpty()) throw new IllegalArgumentException("gimbul exige um caso");
        }
    }

    public record Enquanto(Expressao condicao, Bloco corpo, Posicao posicao)
            implements Comando {
        public Enquanto {
            Objects.requireNonNull(condicao, "condicao");
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record FacaEnquanto(Bloco corpo, Expressao condicao, Posicao posicao)
            implements Comando {
        public FacaEnquanto {
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(condicao, "condicao");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Repetir(Expressao contagem, Bloco corpo, Posicao posicao)
            implements Comando {
        public Repetir {
            Objects.requireNonNull(contagem, "contagem");
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    // No cabeçalho do durb_nazg, a declaração só é válida na inicialização.

    public record Para(Optional<Comando> inicio, Optional<Expressao> condicao,
            Optional<Comando> atualizacao, Bloco corpo, Posicao posicao)
            implements Comando {
        public Para {
            Objects.requireNonNull(inicio, "inicio");
            Objects.requireNonNull(condicao, "condicao");
            Objects.requireNonNull(atualizacao, "atualizacao");
            Objects.requireNonNull(corpo, "corpo");
            Objects.requireNonNull(posicao, "posicao");
            inicio.ifPresent(c -> validarPasso(c, true));
            atualizacao.ifPresent(c -> validarPasso(c, false));
        }

        private static void validarPasso(Comando c, boolean inicial) {
            if (c instanceof ChamadaComando || (inicial && c instanceof VariavelLocal)) return;
            if (c instanceof Atribuicao) return;
            throw new IllegalArgumentException("Comando inválido no cabeçalho de durb_nazg");
        }
    }

    public record Interromper(Posicao posicao)
            implements Comando {
        public Interromper {
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Continuar(Posicao posicao)
            implements Comando {
        public Continuar {
            Objects.requireNonNull(posicao, "posicao");
        }
    }

    public record Retorno(Optional<Expressao> valor, Posicao posicao)
            implements Comando {
        public Retorno {
            Objects.requireNonNull(valor, "valor");
            Objects.requireNonNull(posicao, "posicao");
        }
    }
}
