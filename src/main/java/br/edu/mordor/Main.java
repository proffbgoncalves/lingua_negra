package br.edu.mordor;

import br.edu.mordor.ast.AstBuilder;
import br.edu.mordor.ast.ImpressoraAst;
import br.edu.mordor.frontend.Frontend;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import org.antlr.v4.runtime.Token;

public class Main {
    public static void main(String[] args) {
        int codigo = executar(args);
        if (codigo != 0) System.exit(codigo);
    }

    static int executar(String[] args) {
        if (args.length != 2 || !("--tokens".equals(args[0])
                || "--arvore".equals(args[0]) || "--ast".equals(args[0]))) {
            System.err.println("Uso: (--tokens | --arvore | --ast) arquivo.mrd");
            return 2;
        }
        try {
            var dados = new Frontend().inspecionar(Path.of(args[1]));
            var r = dados.resultado();
            r.errosLexicos().forEach(System.err::println);
            r.errosSintaticos().forEach(System.err::println);
            if ("--tokens".equals(args[0])) {
                for (Token t : dados.tokens()) {
                    String tipo = t.getType() == Token.EOF ? "EOF"
                            : MordorLexer.VOCABULARY.getSymbolicName(t.getType());
                    System.out.printf("%s %s %d:%d%n", tipo, t.getText(),
                            t.getLine(), t.getCharPositionInLine());
                }
            } else if (r.sucesso() && "--ast".equals(args[0])) {
                var programa = new AstBuilder().visitPrograma(r.arvore());
                System.out.print(ImpressoraAst.formatar(programa));
            } else if (r.sucesso()) {
                System.out.println(r.arvore().toStringTree(dados.parser()));
            }
            return r.sucesso() ? 0 : 1;
        } catch (IOException | InvalidPathException erro) {
            System.err.println(erro.getMessage());
            return 1;
        }
    }
}
