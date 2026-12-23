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
    public Programa visitPrograma(ProgramaContext ctx) {
        var recursos = ctx.blocoLug().declaracaoRecurso().stream()
                .map(c -> construir(c, Recurso.class)).toList();
        var globais = ctx.declaracaoGlobal().stream()
                .map(c -> construir(c, Global.class)).toList();
        var rotinas = ctx.declaracaoFuncaoOuProcedimento().stream()
                .map(c -> construir(c, Rotina.class)).toList();
        return new Programa(recursos, globais, rotinas, visitBlocoSetup(ctx.blocoSetup()),
                visitBlocoLoop(ctx.blocoLoop()), origem(ctx));
    }

    private Bloco montarBloco(ParserRuleContext ctx, List<? extends ParserRuleContext> itens) {
        return new Bloco(itens.stream().map(c -> construir(c, Comando.class)).toList(), origem(ctx));
    }

    @Override
    public Bloco visitBlocoSetup(BlocoSetupContext ctx) {
        return montarBloco(ctx, ctx.comandoSetup());
    }

    @Override
    public Bloco visitBlocoLoop(BlocoLoopContext ctx) {
        return montarBloco(ctx, ctx.comando());
    }

    @Override
    public Bloco visitBloco(BlocoContext ctx) {
        return montarBloco(ctx, ctx.comando());
    }

    @Override
    public Comando visitComando(ComandoContext ctx) {
        // Cada alternativa de comando contém exatamente uma sub-regra.
        return construir((ParserRuleContext) ctx.getChild(0), Comando.class);
    }

    @Override
    public Comando visitComandoSetup(ComandoSetupContext ctx) {
        if (ctx.SERIAL_BEGIN() != null) {
            return new IniciarSerial(ctx.INT_LITERAL().getText(), origem(ctx));
        }
        return visitComando(ctx.comando());
    }

    @Override
    public Recurso visitDeclaracaoRecurso(DeclaracaoRecursoContext ctx) {
        return new Recurso(visitTipoRecurso(ctx.tipoRecurso()).capacidade(),
                ctx.ID().getText(), visitPino(ctx.pino()),
                opcional(ctx.expressao()),
                origem(ctx));
    }

    @Override
    public TipoRecurso visitTipoRecurso(TipoRecursoContext ctx) {
        var capacidade = switch (ctx.getStart().getType()) {
            case MordorParser.INPUT -> Capacidade.ENTRADA;
            case MordorParser.INPUT_PULLUP -> Capacidade.ENTRADA_PULLUP;
            case MordorParser.ANALOG_INPUT -> Capacidade.ENTRADA_ANALOGICA;
            case MordorParser.OUTPUT -> Capacidade.SAIDA_DIGITAL;
            case MordorParser.PWM_OUTPUT -> Capacidade.SAIDA_PWM;
            default -> throw new IllegalArgumentException(ctx.getText());
        };
        return new TipoRecurso(capacidade, origem(ctx));
    }

    @Override
    public Pino visitPino(PinoContext ctx) {
        var banco = ctx.DIGITAL_PIN() == null ? BancoPino.ANALOGICO : BancoPino.DIGITAL;
        return new Pino(banco, ctx.INT_LITERAL().getText(), origem(ctx));
    }

    @Override
    public Global visitDeclaracaoGlobal(DeclaracaoGlobalContext ctx) {
        return ctx.declaracaoConstante() == null
                ? visitDeclaracaoVariavelGlobal(ctx.declaracaoVariavelGlobal())
                : visitDeclaracaoConstante(ctx.declaracaoConstante());
    }

    @Override
    public ConstanteGlobal visitDeclaracaoConstante(DeclaracaoConstanteContext ctx) {
        return new ConstanteGlobal(visitTipo(ctx.tipo()), ctx.ID().getText(),
                construir(ctx.expressao(), Expressao.class), origem(ctx));
    }

    @Override
    public VariavelGlobal visitDeclaracaoVariavelGlobal(DeclaracaoVariavelGlobalContext ctx) {
        return new VariavelGlobal(visitTipo(ctx.tipo()), ctx.ID().getText(),
                opcional(ctx.expressao()),
                origem(ctx));
    }

    @Override
    public Comando visitDeclaracaoVariavelLocal(DeclaracaoVariavelLocalContext ctx) {
        Tipo tipo = visitTipo(ctx.tipo());
        String nome = ctx.ID().getText();
        var valor = construir(ctx.expressao(), Expressao.class);
        return ctx.CONST() == null ? new VariavelLocal(tipo, nome, valor, origem(ctx))
                : new ConstanteLocal(tipo, nome, valor, origem(ctx));
    }

    @Override
    public Tipo visitTipo(TipoContext ctx) {
        if (ctx.LBRACK() != null) {
            return new TipoVetor(visitTipoComLargura(ctx.tipoComLargura()), ctx.INT_LITERAL().getText(), origem(ctx));
        }
        if (ctx.tipoComLargura() != null) return visitTipoComLargura(ctx.tipoComLargura());
        var categoria = switch (ctx.getStart().getType()) {
            case MordorParser.TIME_TYPE -> ctx.MILLIS() == null ? Especial.DURACAO : Especial.INSTANTE;
            case MordorParser.TEXT_TYPE -> Especial.TEXTO;
            case MordorParser.OPTIONAL_BYTE_TYPE -> Especial.BYTE_OPCIONAL;
            default -> throw new IllegalArgumentException(ctx.getText());
        };
        return new TipoEspecial(categoria, origem(ctx));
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

    @Override
    public Rotina visitDeclaracaoFuncaoOuProcedimento(DeclaracaoFuncaoOuProcedimentoContext ctx) {
        return ctx.declaracaoFuncao() == null
                ? visitDeclaracaoProcedimento(ctx.declaracaoProcedimento())
                : visitDeclaracaoFuncao(ctx.declaracaoFuncao());
    }

    private List<Parametro> parametrosDaRotina(ListaParametrosContext lista) {
        return lista == null ? List.of() : lista.parametro().stream().map(this::visitParametro).toList();
    }

    @Override
    public Funcao visitDeclaracaoFuncao(DeclaracaoFuncaoContext ctx) {
        return new Funcao(visitTipo(ctx.tipo()), ctx.ID().getText(),
                parametrosDaRotina(ctx.listaParametros()), visitBloco(ctx.bloco()), origem(ctx));
    }

    @Override
    public Procedimento visitDeclaracaoProcedimento(DeclaracaoProcedimentoContext ctx) {
        return new Procedimento(ctx.ID().getText(), parametrosDaRotina(ctx.listaParametros()),
                visitBloco(ctx.bloco()), origem(ctx));
    }

    @Override
    public Parametro visitParametro(ParametroContext ctx) {
        TipoParametro tipo = ctx.tipo() == null
                ? visitTipoRecurso(ctx.tipoRecurso()) : visitTipo(ctx.tipo());
        return new Parametro(tipo, ctx.ID().getText(), origem(ctx));
    }

    private static Nome nome(Token token) {
        return new Nome(token.getText(), origem(token));
    }

    private Atribuicao atribuir(Token id, List<ExpressaoContext> termos) {
        var base = nome(id);
        Referencia alvo = termos.size() == 1 ? base
                : new Indice(base, visitExpressao(termos.getFirst()), base.posicao());
        return new Atribuicao(alvo, visitExpressao(termos.getLast()), base.posicao());
    }

    @Override
    public Atribuicao visitComandoAtribuicao(ComandoAtribuicaoContext ctx) {
        return atribuir(ctx.ID().getSymbol(), ctx.expressao());
    }

    @Override
    public Comando visitComandoAcao(ComandoAcaoContext ctx) {
        var acao = ctx.acaoEspecifica();
        var pos = origem(ctx);
        if (acao.chamada() != null) {
            return new ChamadaComando(construir(acao.chamada(), Chamada.class), pos);
        }
        var valor = construir(acao.expressao(), Expressao.class);
        return switch (acao.getStart().getType()) {
            case MordorParser.SERIAL_PRINT -> new Impressao(FormatoSerial.TEXTO, valor, pos);
            case MordorParser.SERIAL_PRINTLN -> new Impressao(FormatoSerial.TEXTO_COM_QUEBRA, valor, pos);
            case MordorParser.SERIAL_WRITE -> new Impressao(FormatoSerial.BYTE_BRUTO, valor, pos);
            case MordorParser.DELAY -> new Espera(valor, pos);
            case MordorParser.DIGITAL_WRITE -> new EscritaDigital(valor,
                    nome(acao.ID().getSymbol()), pos);
            case MordorParser.ANALOG_WRITE -> new EscritaPwm(
                    nome(acao.ID().getSymbol()), valor, pos);
            default -> throw new IllegalArgumentException(acao.getText());
        };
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

    private Optional<Expressao> opcional(ExpressaoContext expr) {
        return Optional.ofNullable(expr).map(this::visitExpressao);
    }

    @Override
    public Enquanto visitComandoWhile(ComandoWhileContext ctx) {
        return new Enquanto(visitExpressao(ctx.expressao()), visitBloco(ctx.bloco()), origem(ctx));
    }

    @Override
    public Repetir visitComandoRepeat(ComandoRepeatContext ctx) {
        return new Repetir(visitExpressao(ctx.expressao()), visitBloco(ctx.bloco()), origem(ctx));
    }

    @Override
    public FacaEnquanto visitComandoDoWhile(ComandoDoWhileContext ctx) {
        return new FacaEnquanto(visitBloco(ctx.bloco()), visitExpressao(ctx.expressao()), origem(ctx));
    }

    @Override
    public Para visitComandoFor(ComandoForContext ctx) {
        return new Para(Optional.ofNullable(ctx.inicializacaoFor()).map(this::visitInicializacaoFor),
                opcional(ctx.expressao()), Optional.ofNullable(ctx.atualizacaoFor()).map(this::visitAtualizacaoFor),
                visitBloco(ctx.bloco()), origem(ctx));
    }

    @Override
    public Comando visitInicializacaoFor(InicializacaoForContext ctx) {
        if (ctx.tipo() != null) {
            return new VariavelLocal(visitTipo(ctx.tipo()), ctx.ID().getText(),
                    visitExpressao(ctx.expressao(0)), origem(ctx));
        }
        if (ctx.chamada() != null) return new ChamadaComando(visitChamada(ctx.chamada()), origem(ctx));
        return atribuir(ctx.ID().getSymbol(), ctx.expressao());
    }

    @Override
    public Comando visitAtualizacaoFor(AtualizacaoForContext ctx) {
        if (ctx.chamada() != null) return new ChamadaComando(visitChamada(ctx.chamada()), origem(ctx));
        return atribuir(ctx.ID().getSymbol(), ctx.expressao());
    }

    @Override
    public Interromper visitComandoBreak(ComandoBreakContext ctx) {
        return new Interromper(origem(ctx));
    }

    @Override
    public Continuar visitComandoContinue(ComandoContinueContext ctx) {
        return new Continuar(origem(ctx));
    }

    @Override
    public Retorno visitComandoReturn(ComandoReturnContext ctx) {
        return new Retorno(opcional(ctx.expressao()), origem(ctx));
    }

    @Override
    public Se visitComandoIf(ComandoIfContext ctx) {
        var vinculo = Optional.ofNullable(ctx.ID()).map(TerminalNode::getText);
        var senao = Optional.ofNullable(ctx.bloco(1)).map(this::visitBloco);
        return new Se(visitExpressao(ctx.expressao()), vinculo, visitBloco(ctx.bloco(0)), senao, origem(ctx));
    }

    @Override
    public Selecao visitComandoSwitch(ComandoSwitchContext ctx) {
        var casos = ctx.casoSwitch().stream().map(this::visitCasoSwitch).toList();
        var padrao = Optional.ofNullable(ctx.defaultSwitch()).map(c -> visitBloco(c.bloco()));
        return new Selecao(visitExpressao(ctx.expressao()), casos, padrao, origem(ctx));
    }

    @Override
    public Caso visitCasoSwitch(CasoSwitchContext ctx) {
        return new Caso(visitExpressao(ctx.expressao()), visitBloco(ctx.bloco()), origem(ctx));
    }
}
