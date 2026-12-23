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
