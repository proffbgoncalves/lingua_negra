# Etapa 2 · Reconhecimento sintático

A regra de entrada `programa` exige recursos em `lûg`, declarações globais, rotinas, `ash_durb`, `durbatulûk` e EOF, nessa ordem. As listas de declarações e rotinas podem ficar vazias. O marcador `ishi` introduz o corpo de um bloco. A regra `comandoSetup` permite `ash_nazg` diretamente em `ash_durb`. A quantidade, a taxa e a posição inicial são verificações semânticas.

## Executar

Com JDK 21 e Maven, na raiz do projeto, execute:

```sh
mvn clean test
mvn exec:java "-Dexec.args=--tokens exemplos/minimo.mrd"
mvn exec:java "-Dexec.args=--arvore src/test/resources/sintaxe/validos/01-expressoes.mrd"
```

No NetBeans 32, clique no projeto e use **Run Maven → Other Goals**. Informe `clean test` em Goals. Para exibir a árvore, use `exec:java` em Goals e `exec.args=--arvore exemplos/minimo.mrd` em Properties. As classes geradas pelo plugin ANTLR ficam em `target/generated-sources/antlr4`.

## Estrutura da gramática

A gramática fica em `src/main/antlr4/br/edu/mordor/MordorParser.g4`. Um programa tem sempre esta ordem:

```
lûg ishi { recursos da placa }
constantes e variáveis globais
funções e procedimentos
ash_durb ishi { executado uma vez }
durbatulûk ishi { repetido }
```

| Parte | Regras principais |
|---|---|
| Programa | `programa`, `blocoLug`, `blocoSetup`, `blocoLoop` |
| Recursos | `declaracaoRecurso`, `tipoRecurso`, `pino` |
| Globais | `declaracaoConstante`, `declaracaoVariavelGlobal` |
| Rotinas | `declaracaoFuncao`, `declaracaoProcedimento`, `parametro` |
| Tipos | `tipo`, `tipoComLargura`, `tipoBase` |
| Comandos | `bloco`, `comando` e uma regra para cada comando |
| Expressões | de `expressao` a `expressaoPrimaria`, uma regra para cada nível de precedência |

### Como escrever cada construção

| Construção | Exemplo |
|---|---|
| Saída, com valor inicial | `thrakat led = nazg(13) : búrz;` |
| Entrada | `gimbat botao = nazg(2);` |
| Constante | `krimp ashuk limite = 3;` |
| Variável | `ashum<16> x = 10;` |
| Vetor | `[ashuk; 3] v = [1, 2, 3];` |
| Função | `durb ashuk dobro(ashuk n) ishi { thrakul n * 2; }` |
| Procedimento | `durb durb_burz mostrar(ashuk n) ishi { thrak thrak_nazgul n; }` |
| Chamada de procedimento | `thrak mostrar(5);` |
| Atribuição | `v[0] = 7;` |
| Decisão | `gimb x > 5 ishi { x = 0; } gimb_burz ishi { x = 1; }` |
| Leitura da serial | `gimb gimbatul ul lido ishi { thrak thrak_ash lido; }` |
| Seleção | `gimbul v[0] ishi { gimb_ash 7 ishi { x = 2; } gimb_burz ishi { x = 3; } }` |
| Enquanto | `durb_gimb x > 0 ishi { x = x - 1; }` |
| Faça enquanto | `durb_at ishi { x = x + 1; } durb_gimb x < 3;` |
| Laço com contador | `durb_nazg (ashuk i = 0; i < 3; i = i + 1) ishi { v[i] = 0; }` |
| Repetição | `durb_ash 2 ishi { thrak mostrar(1); }` |
| Espera de meio segundo | `thrak krimp_nazg nazgum(1, 2);` |
| Bits, com largura | `v[1] = aghuk<8>(v[0], 0x0F);` |
| Conversão | `ashum y = ashum(v[0]);` |

## Precedência e conversões

| Prioridade, da maior à menor | Construções |
|---|---|
| 1 | Primárias, chamadas, parênteses e índices |
| 2 | Unários `agh_burz` e `-`, à direita |
| 3 | Multiplicação, divisão e resto |
| 4 | Soma e subtração |
| 5 | Relacionais e igualdade, sem encadeamento |
| 6 | Conjunção `agh` |
| 7 | Disjunção `agh_ash` |

Em `1 + 2 * 3`, o produto é o segundo operando da soma. Os operadores aritméticos binários e os dois operadores lógicos associam à esquerda. A gramática limita cada comparação a um operador. Para testar dois limites, escreva `a < b agh b < c`. A regra `tipoComLargura` aceita largura numeral opcional nas declarações e nas conversões, como `ashuk<16>(a)`. A validade do valor da largura pertence à semântica.

## Verificação da sintaxe

Os arquivos ficam em `src/test/resources/sintaxe/{validos,invalidos}`. Os cinco casos negativos passaram pelo lexer. Linhas começam em 1 e colunas em 0. A última coluna traz a saída do compilador local e, para cada programa válido, a árvore do ANTLR Lab em SVG.

| Programa | Objetivo e expectativa | Resultado observado |
|---|---|---|
| 01-expressoes | Aceitar precedência e conversão | [Árvore local](evidencias/etapa2/01-expressoes.txt) · [ANTLR Lab (SVG)](antlrlab/01-expressoes.svg) |
| 02-rotinas | Aceitar função, procedimento, chamada e retorno | [Árvore local](evidencias/etapa2/02-rotinas.txt) · [ANTLR Lab (SVG)](antlrlab/02-rotinas.svg) |
| 03-decisoes | Aceitar condição e seleção múltipla | [Árvore local](evidencias/etapa2/03-decisoes.txt) · [ANTLR Lab (SVG)](antlrlab/03-decisoes.svg) |
| 04-lacos | Aceitar os quatro laços, interrupção e continuação | [Árvore local](evidencias/etapa2/04-lacos.txt) · [ANTLR Lab (SVG)](antlrlab/04-lacos.svg) |
| 05-recursos | Aceitar saída digital, vetor e índice | [Árvore local](evidencias/etapa2/05-recursos.txt) · [ANTLR Lab (SVG)](antlrlab/05-recursos.svg) |
| 01-bloco | Rejeitar falta de ishi | [2:9](evidencias/etapa2/01-bloco.txt) |
| 02-ordem | Rejeitar blocos fora de ordem | [2:0](evidencias/etapa2/02-ordem.txt) |
| 03-gimb | Rejeitar ishi antes do comando | [4:4](evidencias/etapa2/03-gimb.txt) |
| 04-durb-at | Rejeitar ishi antes da condição final | [4:30](evidencias/etapa2/04-durb-at.txt) |
| 05-thrak | Rejeitar ação vazia | [4:9](evidencias/etapa2/05-thrak.txt) |

Os testes adicionais cobrem comparações mistas, larguras inválidas e ausência de `ishi` em funções, casos e laços.

## Como alterar

**Para adicionar um comando**, em `MordorParser.g4`:

1. Crie os tokens no lexer, se for preciso. Veja a [etapa 1](etapa1-lexico.md#como-alterar).
2. Crie a regra e inclua-a nas alternativas de `comando`.
3. Crie o nó e o método `visit...` na AST. Veja a [etapa 3](etapa3-ast.md#como-alterar). Sem eles, a
   opção `--arvore` funciona, mas `--ast` e `--verificar` param com uma exceção.
4. Teste um programa aceito e um rejeitado, com a posição do erro.

**Para adicionar um operador**, inclua-o na regra do nível de precedência dele. Quanto mais perto de
`expressaoPrimaria`, mais cedo ele é calculado. Se for binário, trate-o também em `AstBuilder.dobra`.

O parser só confere a forma. Regras que dependem de tipos, nomes ou valores pertencem à
[etapa 4](etapa4-semantica.md).

| Testes | O que conferem |
|---|---|
| `SintaxeValidaTest`, `SintaxeInvalidaTest` | os dez programas da tabela acima |
| `RegrasSintaticasTest` | regras específicas, como blocos sem `ishi` e comparações encadeadas |
| `ConversaoTest` | conversões com e sem largura |
