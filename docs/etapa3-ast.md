# Etapa 3: árvore abstrata (AST)

A árvore do ANTLR guarda tudo o que está escrito, inclusive parênteses, chaves e ponto e vírgula. A AST
guarda só o significado do programa. É ela que a análise semântica usa.

| Classe | Função |
|---|---|
| `Ast` | define os nós da árvore |
| `AstBuilder` | percorre a árvore do ANTLR e cria os nós |
| `ImpressoraAst` | mostra a árvore em texto |

## Executar

```sh
mvn -q compile exec:java "-Dexec.args=--ast exemplos/etapa3.mrd"
```

## Exemplo

A linha 12 de `exemplos/etapa3.mrd` é:

```
    ashuk valor = 2 + 3 * 4;
```

Na AST, ela aparece assim:

```
comandos[0]: VariavelLocal @12:4 nome=valor
  tipo: TipoBase @12:4 lexema=ashuk
  inicial: Binaria @12:20 operador=SOMA
    esquerda: Literal @12:18 categoria=INTEIRO lexema=2
    direita: Binaria @12:24 operador=MULTIPLICACAO
      esquerda: Literal @12:22 categoria=INTEIRO lexema=3
      direita: Literal @12:26 categoria=INTEIRO lexema=4
```

Em cada linha estão o papel do nó, o tipo dele, a posição (`@linha:coluna`) e os valores simples. A
multiplicação está dentro da soma, porque é calculada primeiro.

## Nós

Todos os nós são `record` do Java, ficam em `Ast.java` e implementam `No`, que tem a posição.

| Grupo | Nós |
|---|---|
| Programa | `Programa`, `Bloco` |
| Recursos | `Recurso`, `Pino` |
| Declarações globais | `VariavelGlobal`, `ConstanteGlobal` |
| Rotinas | `Funcao`, `Procedimento`, `Parametro` |
| Declarações locais | `VariavelLocal`, `ConstanteLocal` |
| Tipos | `TipoBase`, `TipoVetor`, `TipoEspecial`, `TipoRecurso` |
| Valores e nomes | `Literal`, `Nome`, `Indice`, `Lista`, `Duracao` |
| Operações | `Unaria`, `Binaria`, `OperacaoBits`, `Conversao`, `Chamada` |
| Leituras | `LeituraDigital`, `LeituraAnalogica`, `LeituraSerial`, `Relogio` |
| Ações | `IniciarSerial`, `Impressao`, `EscritaDigital`, `EscritaPwm`, `Espera`, `ChamadaComando` |
| Atribuição | `Atribuicao` |
| Decisões | `Se`, `Selecao`, `Caso` |
| Laços | `Enquanto`, `FacaEnquanto`, `Repetir`, `Para` |
| Saltos e retorno | `Interromper`, `Continuar`, `Retorno` |

As declarações locais também são comandos. Assim, continuam na ordem em que foram escritas, e a etapa 4
sabe a partir de que ponto cada nome pode ser usado.

## Decisões de projeto

- **Os nós não mudam depois de criados.** As listas são copiadas, e o que é opcional usa `Optional`.
  Nenhum campo é `null`.
- **Os numerais continuam como texto.** `0x1F` é guardado como `0x1F`. O valor e a faixa são conferidos na
  etapa 4, que conhece o tipo esperado.
- **Os parênteses desaparecem.** Eles só mudam o formato da árvore: em `(2 + 3) * 4`, a soma fica dentro
  da multiplicação.
- **A posição de uma operação binária é a do operador.** Nos outros nós, é a do primeiro token.
- **A largura e o comprimento são separados.** Em `[ashuk<16>; 3]`, a largura é 16 e o comprimento é 3.
- **Só se constrói a AST de um programa sem erros.** Verifique `ResultadoAnalise.sucesso()` antes de
  chamar o `AstBuilder`.

## Como o AstBuilder funciona

O ANTLR gera a classe `MordorParserBaseVisitor`, com um método para cada regra da gramática. O
`AstBuilder` herda dela, e cada método cria o nó correspondente:

```java
var resultado = new Frontend().analisar(Path.of("programa.mrd"));
if (resultado.sucesso()) {
    var programa = new AstBuilder().visitPrograma(resultado.arvore());
    System.out.print(ImpressoraAst.formatar(programa));
}
```

O método `dobra` atende a todas as operações binárias. Ele junta os operandos da esquerda para a
direita, então `10 - 3 - 2` vira `(10 - 3) - 2`.

Se uma regra da gramática não tiver um método no `AstBuilder`, a construção para com a mensagem
`Sem construtor de AST para ...`. Isso evita que uma parte do programa seja ignorada sem aviso.

## Testes

| Classe | O que confere |
|---|---|
| `AstBuilderTest` | a árvore criada a partir do texto: precedência, associação, posições e ordem |
| `ExpressoesTest` | os nós de expressões |
| `DeclaracoesTest` | os nós de recursos, globais, rotinas e tipos |
| `ComandosTest` | os nós de ações, decisões e laços |
| `MainAstTest` | a opção `--ast` |

## Como alterar

**Para adicionar um nó:**

1. Crie o `record` em `Ast.java`, com `Posicao posicao` como último campo. Implemente `Expressao`,
   `Comando` ou `Declaracao`, conforme o caso.
2. Valide os campos no construtor, como nos outros nós.
3. Crie o método `visit...` da regra em `AstBuilder.java`.
4. Teste a estrutura e a posição do nó.
5. Se for uma expressão, trate-a no método `expr` do `VerificadorTipos`. Sem isso, a análise semântica
   para com uma exceção.

**Cuidado com a ordem dos campos.** A `ImpressoraAst` e a classe `Percurso`, da etapa 4, leem os campos do
`record` na ordem em que foram declarados. Um nó novo é percorrido sem mudar essas classes, mas a ordem
dos campos define a ordem da visita.
