package br.edu.mordor.ast;

import br.edu.mordor.MordorParser;
import br.edu.mordor.MordorParser.*;
import br.edu.mordor.MordorParserBaseVisitor;
import static br.edu.mordor.ast.Ast.*;
import org.antlr.v4.runtime.tree.TerminalNode;
import java.util.List;
import java.util.Optional;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.RuleNode;

/** Constrói nós a partir de uma árvore sintática já validada. */
public final class AstBuilder extends MordorParserBaseVisitor<No> {
    private static Posicao origem(Token token) {
        return new Posicao(token.getLine(), token.getCharPositionInLine());
    }

    private static Posicao origem(ParserRuleContext ctx) {
        return origem(ctx.getStart());
    }

    @Override
    public No visitChildren(RuleNode node) {
        String regra = MordorParser.ruleNames[node.getRuleContext().getRuleIndex()];
        throw new UnsupportedOperationException("Sem construtor de AST para " + regra);
    }

    private <T extends No> T construir(ParserRuleContext ctx, Class<T> classe) {
        No resultado = visit(ctx);
        if (!classe.isInstance(resultado)) {
            throw new IllegalStateException("Esperado " + classe.getSimpleName()
                    + " em " + MordorParser.ruleNames[ctx.getRuleIndex()] + " " + origem(ctx));
        }
        return classe.cast(resultado);
    }

    @Override
    public TipoBase visitTipoBase(TipoBaseContext ctx) {
        return new TipoBase(ctx.getText(), Optional.empty(), origem(ctx));
    }

    @Override
    public TipoBase visitTipoComLargura(TipoComLarguraContext ctx) {
        var largura = Optional.ofNullable(ctx.INT_LITERAL()).map(t -> t.getText());
        return new TipoBase(ctx.tipoBase().getText(), largura, origem(ctx));
    }

    private static Nome nome(Token token) {
        return new Nome(token.getText(), origem(token));
    }

    // As camadas da gramática definem a precedência. Cada camada binária associa à esquerda.
    private Expressao dobra(ParserRuleContext ctx) {
        Expressao resultado = construir((ParserRuleContext) ctx.getChild(0), Expressao.class);
        for (int i = 1; i < ctx.getChildCount(); i += 2) {
            Token op = ((TerminalNode) ctx.getChild(i)).getSymbol();
            var direita = construir((ParserRuleContext) ctx.getChild(i + 1), Expressao.class);
            var operador = switch (op.getType()) {
                case MordorParser.PLUS -> OpBinaria.SOMA;
                case MordorParser.MINUS -> OpBinaria.SUBTRACAO;
                case MordorParser.STAR -> OpBinaria.MULTIPLICACAO;
                case MordorParser.SLASH -> OpBinaria.DIVISAO;
                case MordorParser.PERCENT -> OpBinaria.RESTO;
                case MordorParser.LT -> OpBinaria.MENOR;
                case MordorParser.LE -> OpBinaria.MENOR_IGUAL;
                case MordorParser.GT -> OpBinaria.MAIOR;
                case MordorParser.GE -> OpBinaria.MAIOR_IGUAL;
                case MordorParser.EQ -> OpBinaria.IGUAL;
                case MordorParser.NEQ -> OpBinaria.DIFERENTE;
                case MordorParser.AND -> OpBinaria.E;
                case MordorParser.OR -> OpBinaria.OU;
                default -> throw new IllegalArgumentException(op.getText());
            };
            resultado = new Binaria(operador, resultado, direita, origem(op));
        }
        return resultado;
    }

    @Override
    public Expressao visitExpressao(ExpressaoContext ctx) {
        return visitExpressaoOu(ctx.expressaoOu());
    }

    @Override
    public Expressao visitExpressaoOu(ExpressaoOuContext ctx) {
        return dobra(ctx);
    }

    @Override
    public Expressao visitExpressaoE(ExpressaoEContext ctx) {
        return dobra(ctx);
    }

    @Override
    public Expressao visitExpressaoRelacional(ExpressaoRelacionalContext ctx) {
        return dobra(ctx);
    }

    @Override
    public Expressao visitExpressaoAditiva(ExpressaoAditivaContext ctx) {
        return dobra(ctx);
    }

    @Override
    public Expressao visitExpressaoMultiplicativa(ExpressaoMultiplicativaContext ctx) {
        return dobra(ctx);
    }

    @Override
    public Expressao visitExpressaoUnaria(ExpressaoUnariaContext ctx) {
        if (ctx.expressaoPosFixa() != null) return visitExpressaoPosFixa(ctx.expressaoPosFixa());
        var op = ctx.NOT() == null ? OpUnaria.NEGATIVO : OpUnaria.NAO;
        return new Unaria(op, visitExpressaoUnaria(ctx.expressaoUnaria()), origem(ctx));
    }

    @Override
    public Expressao visitExpressaoPosFixa(ExpressaoPosFixaContext ctx) {
        Expressao base = visitExpressaoPrimaria(ctx.expressaoPrimaria());
        for (var indice : ctx.expressao()) {
            base = new Indice(base, visitExpressao(indice), origem(ctx));
        }
        return base;
    }

    private List<Expressao> expressoes(List<ExpressaoContext> itens) {
        return itens.stream().map(this::visitExpressao).toList();
    }

    @Override
    public Chamada visitChamada(ChamadaContext ctx) {
        var args = ctx.argumentos() == null ? List.<Expressao>of() : expressoes(ctx.argumentos().expressao());
        return new Chamada(ctx.ID().getText(), args, origem(ctx));
    }

    @Override
    public Expressao visitExpressaoPrimaria(ExpressaoPrimariaContext ctx) {
        var pos = origem(ctx);
        if (ctx.chamada() != null) return visitChamada(ctx.chamada());
        if (ctx.expressaoBit() != null) return visitExpressaoBit(ctx.expressaoBit());
        if (ctx.tipoComLargura() != null) {
            return new Conversao(visitTipoComLargura(ctx.tipoComLargura()), visitExpressao(ctx.expressao(0)), pos);
        }
        return switch (ctx.getStart().getType()) {
            case MordorParser.INT_LITERAL -> new Literal(CategoriaLiteral.INTEIRO, ctx.getText(), pos);
            case MordorParser.FLOAT_LITERAL -> new Literal(CategoriaLiteral.FLUTUANTE, ctx.getText(), pos);
            case MordorParser.STRING_LITERAL -> new Literal(CategoriaLiteral.TEXTO, ctx.getText(), pos);
            case MordorParser.TRUE, MordorParser.FALSE -> new Literal(CategoriaLiteral.BOOLEANO, ctx.getText(), pos);
            case MordorParser.HIGH, MordorParser.LOW -> new Literal(CategoriaLiteral.NIVEL, ctx.getText(), pos);
            case MordorParser.ID -> nome(ctx.getStart());
            case MordorParser.LPAREN -> visitExpressao(ctx.expressao(0));
            case MordorParser.LBRACK -> new Lista(expressoes(ctx.expressao()), pos);
            case MordorParser.TIME_TYPE -> new Duracao(ctx.INT_LITERAL(0).getText(), ctx.INT_LITERAL(1).getText(), pos);
            case MordorParser.SERIAL_READ -> new LeituraSerial(pos);
            case MordorParser.MILLIS -> new Relogio(pos);
            case MordorParser.DIGITAL_READ -> new LeituraDigital(nome(ctx.ID().getSymbol()), pos);
            case MordorParser.ANALOG_READ -> new LeituraAnalogica(nome(ctx.ID().getSymbol()), pos);
            default -> throw new IllegalArgumentException(ctx.getText());
        };
    }

    @Override
    public OperacaoBits visitExpressaoBit(ExpressaoBitContext ctx) {
        var op = switch (ctx.getStart().getType()) {
            case MordorParser.BIT_AND -> OpBits.E;
            case MordorParser.BIT_OR -> OpBits.OU;
            case MordorParser.BIT_XOR -> OpBits.XOR;
            case MordorParser.BIT_NOT -> OpBits.NAO;
            case MordorParser.SHIFT_LEFT -> OpBits.DESLOCAR_ESQUERDA;
            case MordorParser.SHIFT_RIGHT -> OpBits.DESLOCAR_DIREITA;
            default -> throw new IllegalArgumentException(ctx.getText());
        };
        return new OperacaoBits(op, ctx.INT_LITERAL().getText(), expressoes(ctx.expressao()), origem(ctx));
    }
}
